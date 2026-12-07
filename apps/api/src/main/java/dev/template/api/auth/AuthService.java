package dev.template.api.auth;

import dev.template.api.auth.AuthDtos.LoginRequest;
import dev.template.api.auth.AuthDtos.RegisterRequest;
import dev.template.api.auth.AuthDtos.SessionResponse;
import dev.template.api.auth.AuthDtos.TwoFactorLoginRequest;
import dev.template.api.common.config.AuthProperties;
import dev.template.api.common.error.ApiException;
import dev.template.api.common.security.RateLimiter;
import dev.template.api.common.security.Tokens;
import dev.template.api.common.security.UserPrincipal;
import dev.template.api.user.User;
import dev.template.api.user.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    /** Either a session (tokens) or a 2FA challenge. */
    public record LoginOutcome(User user, IssuedTokens tokens, String challengeToken) {}

    private final UserRepository users;
    private final AuthSessionRepository sessions;
    private final TwoFactorChallengeRepository challenges;
    private final AuthTokenService tokenService;
    private final TwoFactorService twoFactor;
    private final EmailVerificationService emailVerification;
    private final PasswordEncoder passwordEncoder;
    private final RateLimiter rateLimiter;
    private final AuthProperties props;
    private final Clock clock;
    private final String dummyHash;

    public AuthService(
            UserRepository users,
            AuthSessionRepository sessions,
            TwoFactorChallengeRepository challenges,
            AuthTokenService tokenService,
            TwoFactorService twoFactor,
            EmailVerificationService emailVerification,
            PasswordEncoder passwordEncoder,
            RateLimiter rateLimiter,
            AuthProperties props,
            Clock clock) {
        this.users = users;
        this.sessions = sessions;
        this.challenges = challenges;
        this.tokenService = tokenService;
        this.twoFactor = twoFactor;
        this.emailVerification = emailVerification;
        this.passwordEncoder = passwordEncoder;
        this.rateLimiter = rateLimiter;
        this.props = props;
        this.clock = clock;
        this.dummyHash = passwordEncoder.encode("timing-equalizer");
    }

    @Transactional
    public LoginOutcome register(RegisterRequest request, ClientInfo client) {
        String email = User.normalizeEmail(request.email());
        rateLimiter.check("register", client.ip(), email);
        Platform platform = platform(request.platform(), client);
        if (users.existsByEmail(email)) throw ApiException.field("email", "taken");

        User user = new User(email, request.name().trim(), passwordEncoder.encode(request.password()));
        if (request.locale() != null) user.setLocale(request.locale());
        if (request.timezone() != null && !request.timezone().isBlank()) user.setTimezone(request.timezone());
        users.save(user);
        emailVerification.send(user);
        return new LoginOutcome(
                user, tokenService.startSession(user, client.deviceName(request.deviceName()), platform), null);
    }

    @Transactional
    public LoginOutcome login(LoginRequest request, ClientInfo client) {
        String email = User.normalizeEmail(request.email());
        rateLimiter.check("login", client.ip(), email);
        Platform platform = platform(request.platform(), client);
        User user = users.findByEmail(email).orElse(null);
        String hash = user == null ? dummyHash : user.getPasswordHash();
        boolean matches = passwordEncoder.matches(request.password(), hash);
        if (user == null || !matches) throw ApiException.unauthorized(AuthErrors.INVALID_CREDENTIALS);

        String deviceName = client.deviceName(request.deviceName());
        if (user.isTwoFactorEnabled()) {
            String challenge = Tokens.generate("ct_");
            Instant now = clock.instant();
            challenges.save(new TwoFactorChallenge(
                    user, Tokens.sha256(challenge), deviceName, platform, now, now.plus(props.challengeTtl())));
            return new LoginOutcome(user, null, challenge);
        }
        return new LoginOutcome(user, tokenService.startSession(user, deviceName, platform), null);
    }

    /** A wrong code still counts as an attempt: the failure is committed, then the 401 thrown. */
    @Transactional(noRollbackFor = ApiException.class)
    public LoginOutcome loginTwoFactor(TwoFactorLoginRequest request, ClientInfo client) {
        String hash = Tokens.sha256(request.challengeToken());
        rateLimiter.check("two-factor", client.ip(), hash);
        TwoFactorChallenge challenge = challenges
                .findByTokenHash(hash)
                .filter(c -> c.isUsable(clock.instant()))
                .orElseThrow(() -> ApiException.unauthorized(AuthErrors.CHALLENGE_INVALID));
        User user = challenge.getUser();
        if (!twoFactor.verifyLogin(user, request.code(), request.recoveryCode())) {
            challenge.recordFailedAttempt();
            throw ApiException.unauthorized(AuthErrors.TWO_FACTOR_CODE_INVALID);
        }
        challenges.delete(challenge);
        return new LoginOutcome(
                user, tokenService.startSession(user, challenge.getDeviceName(), challenge.getPlatform()), null);
    }

    public IssuedTokens refresh(String refreshToken, ClientInfo client) {
        rateLimiter.check("refresh", client.ip(), refreshToken == null ? null : Tokens.sha256(refreshToken));
        return tokenService.refresh(refreshToken);
    }

    @Transactional
    public void logout(UserPrincipal principal) {
        sessions.findById(principal.sessionId())
                .ifPresent(s -> tokenService.revoke(s, RevokedReason.LOGOUT, clock.instant()));
    }

    @Transactional(readOnly = true)
    public List<SessionResponse> sessions(UserPrincipal principal) {
        return sessions.findActiveByUserId(principal.userId()).stream()
                .map(s -> new SessionResponse(
                        s.getId(),
                        s.getDeviceName(),
                        s.getPlatform(),
                        s.getCreatedAt(),
                        s.getLastUsedAt(),
                        s.getId().equals(principal.sessionId())))
                .toList();
    }

    @Transactional
    public void revokeSession(UserPrincipal principal, UUID sessionId) {
        AuthSession session = sessions.findByIdAndUserId(sessionId, principal.userId())
                .filter(s -> !s.isRevoked())
                .orElseThrow(() -> ApiException.notFound(AuthErrors.SESSION_NOT_FOUND));
        tokenService.revoke(session, RevokedReason.REVOKED_BY_USER, clock.instant());
    }

    @Transactional
    public void revokeOtherSessions(UserPrincipal principal) {
        revokeAll(principal.userId(), RevokedReason.LOGOUT_OTHERS, principal.sessionId());
    }

    /** Revokes every active session of a user, except {@code keep} (may be null). */
    @Transactional
    public void revokeAll(UUID userId, RevokedReason reason, UUID keep) {
        Instant now = clock.instant();
        for (AuthSession session : sessions.findActiveByUserId(userId)) {
            if (!session.getId().equals(keep)) tokenService.revoke(session, reason, now);
        }
    }

    private static Platform platform(Platform requested, ClientInfo client) {
        if (requested != null) return requested;
        if (client.webHeader()) return Platform.WEB;
        throw ApiException.field("platform", "not_null");
    }
}
