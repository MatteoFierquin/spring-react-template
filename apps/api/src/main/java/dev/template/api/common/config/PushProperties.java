package dev.template.api.common.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * @param expoUrl Expo Push Service base URL
 * @param accessToken optional Expo access token (enhanced push security)
 */
@ConfigurationProperties("app.push")
public record PushProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue("https://exp.host") String expoUrl,
        String accessToken) {}
