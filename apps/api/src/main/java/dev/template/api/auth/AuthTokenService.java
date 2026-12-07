package dev.template.api.auth;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import dev.template.api.common.config.AuthProperties;
import dev.template.api.common.error.ApiException;
import dev.template.api.common.jobs.AfterCommit;
import dev.template.api.common.security.AccessTokenAuthenticator;
import dev.template.api.common.security.SecretCipher;
import dev.template.api.common.security.Tokens;
import dev.template.api.common.security.UserPrincipal;
import dev.template.api.user.User;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Predicate;
import javax.crypto.SecretKey;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Opaque sliding tokens. Access tokens are checked against the database on each request (with a
 * short in-memory cache, evicted on revocation). Refresh tokens rotate on every use; replaying a used
 * one revokes the whole session, except within a short grace window where the same new pair is
 * returned (legitimate concurrent refreshes).
 */
@Service
public class AuthTokenService implements AccessTokenAuthenticator {

    static final String ACCESS_PREFIX = "at_";
    static final String REFRESH_PREFIX = "rt_";
    private static final String SUCCESSOR_PURPOSE = "refresh-successor";

    private final AuthTokenRepository tokens;
    private final AuthSessionRepository sessions;
    private final AuthProperties props;
    private final Clock clock;
    private final TransactionTemplate readOnlyTx;
    private final Cache<String, UserPrincipal> cache;

    public AuthTokenService(
            AuthTokenRepository tokens,
            AuthSessionRepository sessions,
            AuthProperties props,
            Clock clock,
            PlatformTransactionManager txManager) {
        this.tokens = tokens;
        this.sessions = sessions;
        this.props = props;
        this.clock = clock;
        this.readOnlyTx = new TransactionTemplate(txManager);
        this.readOnlyTx.setReadOnly(true);
        this.cache = Caffeine.newBuilder()
                .expireAfterWrite(props.accessTokenCacheTtl())
                .maximumSize(50_000)
                .build();
    }

    /** Creates a session for a device and its first token pair. */
    @Transactional
    public IssuedTokens startSession(User user, String deviceName, Platform platform) {
        Instant now = clock.instant();
        Instant absolute = props.sessionMaxLifetime() == null ? null : now.plus(props.sessionMaxLifetime());
        AuthSession session = sessions.save(new AuthSession(user, deviceName, platform, now, absolute));
        return issue(session, now);
    }

    @Override
    public Optional<UserPrincipal> authenticate(String accessToken) {
        if (accessToken == null || !accessToken.startsWith(ACCESS_PREFIX)) return Optional.empty();
        String hash = Tokens.sha256(accessToken);
        Instant now = clock.instant();
        UserPrincipal cached = cache.getIfPresent(hash);
        if (cached != null) {
            return now.isBefore(cached.expiresAt()) ? Optional.of(cached) : Optional.empty();
        }
        UserPrincipal principal = readOnlyTx.execute(status -> tokens.findWithSessionByHash(hash, TokenType.ACCESS)
                .filter(t -> !t.isExpired(now))
                .filter(t -> !t.getSession().isRevoked() && !t.getSession().isPastAbsoluteExpiry(now))
                .map(t -> {
                    User user = t.getSession().getUser();
                    return new UserPrincipal(
                            user.getId(),
                            t.getSession().getId(),
                            user.getEmail(),
                            user.authorities(),
                            t.getExpiresAt());
                })
                .orElse(null));
        if (principal == null) return Optional.empty();
        cache.put(hash, principal);
        return Optional.of(principal);
    }

    /**
     * Exchanges a refresh token for a new pair. Failures that must persist (reuse detection revoking
     * the session) are committed before the 401 is thrown.
     */
    @Transactional(noRollbackFor = ApiException.class)
    public IssuedTokens refresh(String refreshToken) {
        if (refreshToken == null || !refreshToken.startsWith(REFRESH_PREFIX)) {
            throw ApiException.unauthorized(AuthErrors.REFRESH_INVALID);
        }
        Instant now = clock.instant();
        AuthToken token = tokens.findForUpdate(Tokens.sha256(refreshToken), TokenType.REFRESH)
                .orElseThrow(() -> ApiException.unauthorized(AuthErrors.REFRESH_INVALID));
        AuthSession session = token.getSession();

        if (session.isRevoked()) {
            throw ApiException.unauthorized(AuthErrors.REFRESH_INVALID);
        }
        if (session.isPastAbsoluteExpiry(now)) {
            revoke(session, RevokedReason.EXPIRED, now);
            throw ApiException.unauthorized(AuthErrors.SESSION_EXPIRED);
        }
        if (token.getUsedAt() != null) {
            return replayWithinGrace(token, refreshToken, now).orElseThrow(() -> {
                revoke(session, RevokedReason.REUSE_DETECTED, now);
                return ApiException.unauthorized(AuthErrors.REFRESH_REUSED);
            });
        }
        if (token.isExpired(now)) {
            throw ApiException.unauthorized(AuthErrors.REFRESH_INVALID);
        }

        // Rotation: the current access token dies with the old refresh token.
        tokens.deleteBySessionIdAndType(session.getId(), TokenType.ACCESS);
        evictSession(session.getId());
        session.touch(now);
        IssuedTokens issued = issue(session, now);
        token.markUsed(now, encryptSuccessor(refreshToken, issued));
        return issued;
    }

    /** A used refresh token presented again shortly after: same answer, if that answer is still live. */
    private Optional<IssuedTokens> replayWithinGrace(AuthToken token, String refreshToken, Instant now) {
        if (token.getSuccessorPayload() == null
                || token.getUsedAt().plus(props.refreshReuseGrace()).isBefore(now)) {
            return Optional.empty();
        }
        IssuedTokens successor = decryptSuccessor(refreshToken, token.getSuccessorPayload());
        boolean successorUnused = tokens.findWithSessionByHash(
                        Tokens.sha256(successor.refreshToken()), TokenType.REFRESH)
                .map(t -> t.getUsedAt() == null)
                .orElse(false);
        return successorUnused ? Optional.of(successor) : Optional.empty();
    }

    @Transactional
    public void revoke(AuthSession session, RevokedReason reason, Instant now) {
        session.revoke(reason, now);
        evictSession(session.getId());
    }

    public void evictSession(UUID sessionId) {
        evict(p -> p.sessionId().equals(sessionId));
    }

    public void evictUser(UUID userId) {
        evict(p -> p.userId().equals(userId));
    }

    /** Evict now, and again after commit (a concurrent read may have re-cached the old state). */
    private void evict(Predicate<UserPrincipal> predicate) {
        cache.asMap().values().removeIf(predicate);
        AfterCommit.run(() -> cache.asMap().values().removeIf(predicate));
    }

    private IssuedTokens issue(AuthSession session, Instant now) {
        String access = Tokens.generate(ACCESS_PREFIX);
        String refresh = Tokens.generate(REFRESH_PREFIX);
        Instant accessExpires = cap(now.plus(props.accessTokenTtl()), session);
        Instant refreshExpires = cap(now.plus(props.refreshTokenTtl()), session);
        tokens.save(new AuthToken(session, TokenType.ACCESS, Tokens.sha256(access), now, accessExpires));
        tokens.save(new AuthToken(session, TokenType.REFRESH, Tokens.sha256(refresh), now, refreshExpires));
        return new IssuedTokens(session.getId(), session.getPlatform(), access, accessExpires, refresh, refreshExpires);
    }

    private static Instant cap(Instant expiresAt, AuthSession session) {
        Instant absolute = session.getAbsoluteExpiresAt();
        return absolute != null && absolute.isBefore(expiresAt) ? absolute : expiresAt;
    }

    private static byte[] encryptSuccessor(String refreshToken, IssuedTokens issued) {
        SecretKey key = SecretCipher.deriveKey(refreshToken, SUCCESSOR_PURPOSE);
        return SecretCipher.encrypt(key, issued.serialize().getBytes(StandardCharsets.UTF_8));
    }

    private static IssuedTokens decryptSuccessor(String refreshToken, byte[] payload) {
        SecretKey key = SecretCipher.deriveKey(refreshToken, SUCCESSOR_PURPOSE);
        return IssuedTokens.deserialize(new String(SecretCipher.decrypt(key, payload), StandardCharsets.UTF_8));
    }
}
