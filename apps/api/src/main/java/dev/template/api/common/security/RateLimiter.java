package dev.template.api.common.security;

import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import dev.template.api.common.config.RateLimitProperties;
import dev.template.api.common.error.TooManyRequestsException;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import java.time.Duration;
import java.util.Locale;
import java.util.concurrent.TimeUnit;
import org.springframework.stereotype.Component;

/**
 * In-memory Bucket4j limiter (one instance: no Redis). Each named policy checks a per-IP bucket and a
 * per-key bucket (email, user id...). Over the limit: 429 {@code auth.too_many_attempts} + Retry-After.
 */
@Component
public class RateLimiter {

    public static final String TOO_MANY_ATTEMPTS = "auth.too_many_attempts";

    private final RateLimitProperties properties;
    private final Cache<String, Bucket> buckets = Caffeine.newBuilder()
            .expireAfterAccess(Duration.ofHours(2))
            .maximumSize(100_000)
            .build();

    public RateLimiter(RateLimitProperties properties) {
        this.properties = properties;
    }

    public void check(String policyName, String ip, String key) {
        if (!properties.enabled()) return;
        RateLimitProperties.Policy policy = properties.policy(policyName);
        consume(policyName + ":ip:" + ip, policy.perIp());
        if (key != null && !key.isBlank()) {
            consume(policyName + ":key:" + key.trim().toLowerCase(Locale.ROOT), policy.perKey());
        }
    }

    /** Forget every bucket (tests). */
    public void reset() {
        buckets.invalidateAll();
    }

    private void consume(String bucketKey, RateLimitProperties.Limit limit) {
        if (limit == null) return;
        Bucket bucket = buckets.get(
                bucketKey,
                k -> Bucket.builder()
                        .addLimit(Bandwidth.builder()
                                .capacity(limit.capacity())
                                .refillGreedy(limit.capacity(), limit.period())
                                .build())
                        .build());
        ConsumptionProbe probe = bucket.tryConsumeAndReturnRemaining(1);
        if (!probe.isConsumed()) {
            long seconds = TimeUnit.NANOSECONDS.toSeconds(probe.getNanosToWaitForRefill()) + 1;
            throw new TooManyRequestsException(TOO_MANY_ATTEMPTS, seconds);
        }
    }
}
