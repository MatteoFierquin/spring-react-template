package dev.template.api.common.config;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/** @param pendingTtl uploads never confirmed are purged after this delay */
@ConfigurationProperties("app.media")
public record MediaProperties(@DefaultValue("24h") Duration pendingTtl) {}
