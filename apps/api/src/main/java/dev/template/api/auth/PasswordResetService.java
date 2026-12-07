package dev.template.api.auth;

import dev.template.api.common.config.AuthProperties;
import dev.template.api.common.error.ApiException;
import dev.template.api.common.security.RateLimiter;
import dev.template.api.common.security.Tokens;
import dev.template.api.user.User;
import dev.template.api.user.UserRepository;
import java.time.Clock;
import java.time.Instant;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PasswordResetService {

    private final PasswordResetTokenRepository tokens;
    private final UserRepository users;
    private final AuthService authService;
    private final AuthMails mails;
    private final PasswordEncoder passwordEncoder;
    private final RateLimiter rateLimiter;
    private final AuthProperties props;
    private final Clock clock;

    public PasswordResetService(
            PasswordResetTokenRepository tokens,
            UserRepository users,
            AuthService authService,
            AuthMails mails,
            PasswordEncoder passwordEncoder,
            RateLimiter rateLimiter,
            AuthProperties props,
            Clock clock) {
        this.tokens = tokens;
        this.users = users;
        this.authService = authService;
        this.mails = mails;
        this.passwordEncoder = passwordEncoder;
        this.rateLimiter = rateLimiter;
        this.props = props;
        this.clock = clock;
    }

    /** Always "accepted": whether the account exists is never revealed. */
    @Transactional
    public void forgot(String rawEmail, String ip) {
        String email = User.normalizeEmail(rawEmail);
        rateLimiter.check("password-forgot", ip, email);
        users.findByEmail(email).ifPresent(user -> {
            String token = Tokens.generate("pr_");
            Instant now = clock.instant();
            tokens.save(new PasswordResetToken(user, Tokens.sha256(token), now, now.plus(props.passwordResetTtl())));
            mails.resetPassword(user, token);
        });
    }

    /** Sets the new password and signs the user out everywhere. */
    @Transactional
    public void reset(String token, String newPassword) {
        Instant now = clock.instant();
        PasswordResetToken stored = tokens.findByTokenHash(Tokens.sha256(token))
                .filter(t -> t.isUsable(now))
                .orElseThrow(() -> ApiException.badRequest(AuthErrors.RESET_TOKEN_INVALID));
        User user = stored.getUser();
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        if (user.getEmailVerifiedAt() == null) user.setEmailVerifiedAt(now); // the link proved the address
        tokens.deleteByUserId(user.getId());
        authService.revokeAll(user.getId(), RevokedReason.PASSWORD_RESET, null);
    }
}
