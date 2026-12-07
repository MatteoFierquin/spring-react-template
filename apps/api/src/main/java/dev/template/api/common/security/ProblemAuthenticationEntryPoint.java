package dev.template.api.common.security;

import dev.template.api.common.error.ErrorCodes;
import dev.template.api.common.error.ProblemWriter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

/** 401 / 403 raised by the filter chain, rendered as ProblemDetail. */
@Component
public class ProblemAuthenticationEntryPoint implements AuthenticationEntryPoint, AccessDeniedHandler {

    /** Request attribute a filter can set to refine the 401 code (e.g. {@code auth.token_expired}). */
    public static final String ERROR_CODE_ATTRIBUTE = ProblemAuthenticationEntryPoint.class.getName() + ".code";

    private final ProblemWriter writer;

    public ProblemAuthenticationEntryPoint(ProblemWriter writer) {
        this.writer = writer;
    }

    @Override
    public void commence(HttpServletRequest request, HttpServletResponse response, AuthenticationException ex)
            throws IOException {
        String code = request.getAttribute(ERROR_CODE_ATTRIBUTE) instanceof String c ? c : ErrorCodes.UNAUTHENTICATED;
        writer.write(response, HttpStatus.UNAUTHORIZED, code);
    }

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException ex)
            throws IOException {
        writer.write(response, HttpStatus.FORBIDDEN, ErrorCodes.FORBIDDEN);
    }
}
