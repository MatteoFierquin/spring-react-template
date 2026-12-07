package dev.template.api.auth;

import dev.template.api.common.config.AuthProperties;
import dev.template.api.common.error.ApiException;
import dev.template.api.common.security.RateLimiter;
import dev.template.api.common.security.Tokens;
import dev.template.api.user.User;
import dev.template.api.user.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmailVerificationService {

    private final EmailVerificationTokenRepository tokens;
    private final UserRepository users;
    private final AuthMails mails;
    private final RateLimiter rateLimiter;
    private final AuthProperties props;
    private final Clock clock;

    public EmailVerificationService(
            EmailVerificationTokenRepository tokens,
            UserRepository users,
            AuthMails mails,
            RateLimiter rateLimiter,
            AuthProperties props,
            Clock clock) {
        this.tokens = tokens;
        this.users = users;
        this.mails = mails;
        this.rateLimiter = rateLimiter;
        this.props = props;
        this.clock = clock;
    }

    @Transactional
    public void send(User user) {
        String token = Tokens.generate("ev_");
        Instant now = clock.instant();
        tokens.save(
                new EmailVerificationToken(user, Tokens.sha256(token), now, now.plus(props.emailVerificationTtl())));
        mails.verifyEmail(user, token);
    }

    @Transactional
    public void resend(UUID userId, String ip) {
        User user = users.findById(userId).orElseThrow();
        if (user.getEmailVerifiedAt() != null) throw ApiException.conflict(AuthErrors.EMAIL_ALREADY_VERIFIED);
        rateLimiter.check("password-forgot", ip, "verify:" + user.getId());
        send(user);
    }

    @Transactional
    public void verify(String token) {
        Instant now = clock.instant();
        EmailVerificationToken stored = tokens.findByTokenHash(Tokens.sha256(token))
                .filter(t -> t.isUsable(now))
                .orElseThrow(() -> ApiException.badRequest(AuthErrors.VERIFICATION_TOKEN_INVALID));
        User user = stored.getUser();
        stored.markUsed(now);
        if (user.getEmailVerifiedAt() == null) {
            user.setEmailVerifiedAt(now);
            mails.welcome(user);
        }
    }
}
