package dev.template.api.common.config;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param name app name (emails, TOTP issuer)
 * @param webUrl public URL of apps/web: links in emails point there
 * @param corsAllowedOrigins only needed when a front is served from another origin than the API
 * @param encryptionKey base64 AES-256 key for secrets at rest (TOTP secrets)
 * @param mail sender identity
 */
@ConfigurationProperties("app")
public record AppProperties(
        @DefaultValue("Template") String name,
        @DefaultValue("http://localhost:5173") String webUrl,
        @DefaultValue List<String> corsAllowedOrigins,
        String encryptionKey,
        @DefaultValue Mail mail) {

    public record Mail(
            @DefaultValue("Template <no-reply@localhost>") String from) {}
}
