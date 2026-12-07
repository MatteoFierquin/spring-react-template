package dev.template.api.auth;

import dev.template.api.common.web.IdEntity;
import dev.template.api.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

/** Issued by login when 2FA is on: proves the password step, carries the device info to the 2nd step. */
@Entity
@Table(name = "two_factor_challenges")
public class TwoFactorChallenge extends IdEntity {

    public static final int MAX_ATTEMPTS = 5;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "token_hash", nullable = false, unique = true)
    private String tokenHash;

    @Column(name = "device_name")
    private String deviceName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Platform platform;

    @Column(nullable = false)
    private int attempts;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected TwoFactorChallenge() {}

    public TwoFactorChallenge(
            User user, String tokenHash, String deviceName, Platform platform, Instant now, Instant expiresAt) {
        this.user = user;
        this.tokenHash = tokenHash;
        this.deviceName = deviceName;
        this.platform = platform;
        this.createdAt = now;
        this.expiresAt = expiresAt;
    }

    public boolean isUsable(Instant now) {
        return attempts < MAX_ATTEMPTS && now.isBefore(expiresAt);
    }

    public void recordFailedAttempt() {
        attempts++;
    }

    public User getUser() {
        return user;
    }

    public String getDeviceName() {
        return deviceName;
    }

    public Platform getPlatform() {
        return platform;
    }
}
