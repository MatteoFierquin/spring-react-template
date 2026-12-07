package dev.template.api.auth;

import dev.template.api.common.config.AuthProperties;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import net.javacrumbs.shedlock.spring.annotation.SchedulerLock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Daily purge of expired tokens, challenges and dead sessions. */
@Component
public class AuthCleanupJob {

    private static final Logger log = LoggerFactory.getLogger(AuthCleanupJob.class);
    /** Revoked sessions stay visible a little while (support, audit) before being deleted. */
    private static final Duration REVOKED_RETENTION = Duration.ofDays(7);

    private final AuthTokenRepository tokens;
    private final AuthSessionRepository sessions;
    private final PasswordResetTokenRepository resetTokens;
    private final EmailVerificationTokenRepository verificationTokens;
    private final TwoFactorChallengeRepository challenges;
    private final AuthProperties props;
    private final Clock clock;

    public AuthCleanupJob(
            AuthTokenRepository tokens,
            AuthSessionRepository sessions,
            PasswordResetTokenRepository resetTokens,
            EmailVerificationTokenRepository verificationTokens,
            TwoFactorChallengeRepository challenges,
            AuthProperties props,
            Clock clock) {
        this.tokens = tokens;
        this.sessions = sessions;
        this.resetTokens = resetTokens;
        this.verificationTokens = verificationTokens;
        this.challenges = challenges;
        this.props = props;
        this.clock = clock;
    }

    @Scheduled(cron = "${app.auth.cleanup-cron:0 30 3 * * *}", zone = "UTC")
    @SchedulerLock(name = "auth-cleanup")
    @Transactional
    public void purge() {
        Instant now = clock.instant();
        int t = tokens.deleteExpired(now);
        int s = sessions.deleteStale(now.minus(REVOKED_RETENTION), now.minus(props.refreshTokenTtl()), now);
        int r = resetTokens.deleteExpired(now);
        int v = verificationTokens.deleteExpired(now);
        int c = challenges.deleteExpired(now);
        log.info("Auth cleanup: {} tokens, {} sessions, {} reset, {} verification, {} challenges", t, s, r, v, c);
    }
}
