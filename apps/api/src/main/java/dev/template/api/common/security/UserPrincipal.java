package dev.template.api.common.security;

import java.time.Instant;
import java.util.Collection;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

/** The authenticated caller, built from a valid access token. */
public record UserPrincipal(UUID userId, UUID sessionId, String email, Set<String> authorities, Instant expiresAt) {

    public Collection<? extends GrantedAuthority> grantedAuthorities() {
        return authorities.stream().map(SimpleGrantedAuthority::new).toList();
    }

    public boolean hasAuthority(String authority) {
        return authorities.contains(authority);
    }
}
