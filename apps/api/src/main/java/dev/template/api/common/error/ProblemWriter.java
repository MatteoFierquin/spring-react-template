package dev.template.api.common.error;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

/** Writes a ProblemDetail from places outside Spring MVC (filters, security entry points). */
@Component
public class ProblemWriter {

    private final JsonMapper jsonMapper;

    public ProblemWriter(JsonMapper jsonMapper) {
        this.jsonMapper = jsonMapper;
    }

    public void write(HttpServletResponse response, ProblemDetail problem) throws IOException {
        response.setStatus(problem.getStatus());
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        jsonMapper.writeValue(response.getOutputStream(), problem);
    }

    public void write(HttpServletResponse response, HttpStatus status, String code) throws IOException {
        write(response, Problems.of(status, code));
    }

    public void write(HttpServletResponse response, ApiException ex) throws IOException {
        if (ex instanceof TooManyRequestsException tooMany) {
            response.setHeader("Retry-After", Long.toString(tooMany.getRetryAfterSeconds()));
        }
        write(response, Problems.of(ex));
    }
}
