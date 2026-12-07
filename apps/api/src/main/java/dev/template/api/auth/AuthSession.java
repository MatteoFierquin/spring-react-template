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

/** One session per device: the "family" all its rotated tokens belong to. */
@Entity
@Table(name = "auth_sessions")
public class AuthSession extends IdEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "device_name")
    private String deviceName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Platform platform;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "last_used_at", nullable = false)
    private Instant lastUsedAt;

    @Column(name = "absolute_expires_at")
    private Instant absoluteExpiresAt;

    @Column(name = "revoked_at")
    private Instant revokedAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "revoked_reason")
    private RevokedReason revokedReason;

    protected AuthSession() {}

    public AuthSession(User user, String deviceName, Platform platform, Instant now, Instant absoluteExpiresAt) {
        this.user = user;
        this.deviceName = deviceName;
        this.platform = platform;
        this.createdAt = now;
        this.lastUsedAt = now;
        this.absoluteExpiresAt = absoluteExpiresAt;
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    public boolean isPastAbsoluteExpiry(Instant now) {
        return absoluteExpiresAt != null && !now.isBefore(absoluteExpiresAt);
    }

    public void revoke(RevokedReason reason, Instant now) {
        if (revokedAt == null) {
            revokedAt = now;
            revokedReason = reason;
        }
    }

    public void touch(Instant now) {
        lastUsedAt = now;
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

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getLastUsedAt() {
        return lastUsedAt;
    }

    public Instant getAbsoluteExpiresAt() {
        return absoluteExpiresAt;
    }

    public Instant getRevokedAt() {
        return revokedAt;
    }

    public RevokedReason getRevokedReason() {
        return revokedReason;
    }
}
