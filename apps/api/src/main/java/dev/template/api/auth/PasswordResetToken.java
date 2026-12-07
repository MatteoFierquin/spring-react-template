package dev.template.api.auth;

import dev.template.api.user.User;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "password_reset_tokens")
public class PasswordResetToken extends OneTimeToken {

    protected PasswordResetToken() {}

    public PasswordResetToken(User user, String tokenHash, Instant now, Instant expiresAt) {
        super(user, tokenHash, now, expiresAt);
    }
}
