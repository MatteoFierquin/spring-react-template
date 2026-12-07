package dev.template.api.common.config;

import java.time.Duration;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Named policies, e.g. {@code app.rate-limit.policies.login.per-email.capacity=5}. Each policy has a
 * per-IP and a per-email (or per-subject) limit; both must have tokens left.
 */
@ConfigurationProperties("app.rate-limit")
public record RateLimitProperties(@DefaultValue("true") boolean enabled, Map<String, Policy> policies) {

    public record Policy(Limit perIp, Limit perKey) {}

    public record Limit(int capacity, Duration period) {}

    public Policy policy(String name) {
        Policy policy = policies == null ? null : policies.get(name);
        if (policy == null) throw new IllegalStateException("No rate limit policy named " + name);
        return policy;
    }
}
