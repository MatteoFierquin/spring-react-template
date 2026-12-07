package dev.template.api.common.config;

import dev.template.api.common.security.UserPrincipal;
import org.javers.spring.auditable.AuthorProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/**
 * JaVers audit: repositories annotated with {@code @JaversSpringDataAuditable} record a snapshot on
 * each save/delete. The author is the signed-in user's email, or "system".
 */
@Configuration
public class AuditConfig {

    @Bean
    AuthorProvider authorProvider() {
        return () -> {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            return auth != null && auth.getPrincipal() instanceof UserPrincipal p ? p.email() : "system";
        };
    }
}
