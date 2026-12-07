package dev.template.api.common.config;

import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Configuration;

/**
 * {@code @Cacheable} backed by Caffeine (in memory, per instance: no Redis). Configure with
 * {@code spring.cache.caffeine.spec} and {@code spring.cache.cache-names}. Example: NoteService#stats.
 */
@Configuration
@EnableCaching
public class CacheConfig {}
