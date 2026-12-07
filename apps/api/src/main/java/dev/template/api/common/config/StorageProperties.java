package dev.template.api.common.config;

import java.net.URI;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * S3-compatible storage: Garage in dev, a managed S3 in prod.
 *
 * @param endpoint S3 endpoint used by the API; null = AWS default for the region
 * @param publicEndpoint endpoint written into presigned URLs, when clients reach the storage through
 *     another host than the API (e.g. {@code http://10.0.2.2:3900} for the Android emulator)
 * @param pathStyle path-style URLs ({@code endpoint/bucket/key}), required by Garage/MinIO
 */
@ConfigurationProperties("app.storage")
public record StorageProperties(
        URI endpoint,
        URI publicEndpoint,
        @DefaultValue("us-east-1") String region,
        String bucket,
        @DefaultValue("true") boolean pathStyle,
        String accessKey,
        String secretKey,
        @DefaultValue("15m") Duration uploadUrlTtl,
        @DefaultValue("60m") Duration downloadUrlTtl) {}
