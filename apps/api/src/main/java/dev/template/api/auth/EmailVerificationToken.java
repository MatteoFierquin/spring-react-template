package dev.template.api.auth;

import dev.template.api.user.User;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "email_verification_tokens")
public class EmailVerificationToken extends OneTimeToken {

    protected EmailVerificationToken() {}

    public EmailVerificationToken(User user, String tokenHash, Instant now, Instant expiresAt) {
        super(user, tokenHash, now, expiresAt);
    }
}
