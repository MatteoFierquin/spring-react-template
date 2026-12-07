package dev.template.api.common.security;

import dev.template.api.common.error.ApiException;
import dev.template.api.common.error.ErrorCodes;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

public final class CurrentUser {

    private CurrentUser() {}

    public static UserPrincipal get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal principal) {
            return principal;
        }
        throw ApiException.unauthorized(ErrorCodes.UNAUTHENTICATED);
    }
}
