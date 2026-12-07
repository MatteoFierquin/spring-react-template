package dev.template.api.common.error;

import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;

/** Builds the ProblemDetail shape shared by the handler, the security entry points and filters. */
public final class Problems {

    public static final String CODE = "code";
    public static final String ERRORS = "errors";

    private Problems() {}

    public static ProblemDetail of(HttpStatusCode status, String code) {
        ProblemDetail problem = ProblemDetail.forStatus(status);
        problem.setProperty(CODE, code);
        return problem;
    }

    public static ProblemDetail of(ApiException ex) {
        ProblemDetail problem = of(ex.getStatus(), ex.getCode());
        ex.getArgs().forEach(problem::setProperty);
        if (!ex.getErrors().isEmpty()) {
            problem.setProperty(ERRORS, ex.getErrors());
        }
        return problem;
    }

    public static ProblemDetail validation(HttpStatusCode status, Map<String, List<String>> errors) {
        ProblemDetail problem = of(status, ErrorCodes.VALIDATION_FAILED);
        problem.setProperty(ERRORS, errors);
        return problem;
    }
}
