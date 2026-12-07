package dev.template.api.common.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param accessTokenTtl lifetime of an access token
 * @param refreshTokenTtl sliding lifetime of a refresh token (renewed on each refresh)
 * @param sessionMaxLifetime absolute lifetime of a session, whatever the refreshes; null = unlimited
 * @param refreshReuseGrace window during which a just-used refresh token returns the same new pair
 * @param accessTokenCacheTtl how long a validated access token is cached in memory (keep it short)
 * @param challengeTtl lifetime of the 2FA challenge returned by login
 * @param passwordResetTtl lifetime of a password reset link
 * @param emailVerificationTtl lifetime of an email verification link
 */
@ConfigurationProperties("app.auth")
public record AuthProperties(
        @DefaultValue("60m") Duration accessTokenTtl,
        @DefaultValue("30d") Duration refreshTokenTtl,
        Duration sessionMaxLifetime,
        @DefaultValue("10s") Duration refreshReuseGrace,
        @DefaultValue("30s") Duration accessTokenCacheTtl,
        @DefaultValue("5m") Duration challengeTtl,
        @DefaultValue("60m") Duration passwordResetTtl,
        @DefaultValue("48h") Duration emailVerificationTtl,
        @DefaultValue Cookie refreshCookie) {

    /** Web clients get their refresh token in this cookie instead of the JSON body. */
    public record Cookie(
            @DefaultValue("refresh_token") String name,
            @DefaultValue("/api/v1/auth") String path,
            @DefaultValue("true") boolean secure) {}
}
