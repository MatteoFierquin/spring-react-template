package dev.template.api.common.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * {@code Authorization: Bearer at_...} → {@link UserPrincipal}. An invalid token leaves the request
 * anonymous (public endpoints still work); protected ones answer 401 {@code auth.token_invalid}.
 */
public class BearerTokenAuthenticationFilter extends OncePerRequestFilter {

    public static final String INVALID_TOKEN_CODE = "auth.token_invalid";

    private final AccessTokenAuthenticator authenticator;

    public BearerTokenAuthenticationFilter(AccessTokenAuthenticator authenticator) {
        this.authenticator = authenticator;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (header != null && header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            String token = header.substring(7).trim();
            authenticator
                    .authenticate(token)
                    .ifPresentOrElse(
                            principal -> {
                                var auth = new UsernamePasswordAuthenticationToken(
                                        principal, null, principal.grantedAuthorities());
                                SecurityContext context = SecurityContextHolder.createEmptyContext();
                                context.setAuthentication(auth);
                                SecurityContextHolder.setContext(context);
                            },
                            () -> request.setAttribute(
                                    ProblemAuthenticationEntryPoint.ERROR_CODE_ATTRIBUTE, INVALID_TOKEN_CODE));
        }
        chain.doFilter(request, response);
    }
}
