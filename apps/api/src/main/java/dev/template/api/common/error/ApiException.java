package dev.template.api.common.error;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;

/**
 * Business error rendered as a ProblemDetail. {@code code} is stable and translated by the clients;
 * {@code args} are exposed as extra ProblemDetail properties (never a translated message).
 */
public class ApiException extends RuntimeException {

    private final String code;
    private final HttpStatus status;
    private final Map<String, Object> args = new LinkedHashMap<>();
    private final Map<String, List<String>> errors = new LinkedHashMap<>();

    public ApiException(String code, HttpStatus status) {
        super(code);
        this.code = code;
        this.status = status;
    }

    public static ApiException badRequest(String code) {
        return new ApiException(code, HttpStatus.BAD_REQUEST);
    }

    public static ApiException unauthorized(String code) {
        return new ApiException(code, HttpStatus.UNAUTHORIZED);
    }

    public static ApiException forbidden(String code) {
        return new ApiException(code, HttpStatus.FORBIDDEN);
    }

    public static ApiException notFound(String code) {
        return new ApiException(code, HttpStatus.NOT_FOUND);
    }

    public static ApiException conflict(String code) {
        return new ApiException(code, HttpStatus.CONFLICT);
    }

    /** 422-style field error, rendered like a Bean Validation failure. */
    public static ApiException field(String field, String fieldCode) {
        return new ApiException(ErrorCodes.VALIDATION_FAILED, HttpStatus.BAD_REQUEST).withFieldError(field, fieldCode);
    }

    public ApiException withArg(String name, Object value) {
        args.put(name, value);
        return this;
    }

    public ApiException withFieldError(String field, String fieldCode) {
        errors.computeIfAbsent(field, k -> new java.util.ArrayList<>()).add(fieldCode);
        return this;
    }

    public String getCode() {
        return code;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public Map<String, Object> getArgs() {
        return args;
    }

    public Map<String, List<String>> getErrors() {
        return errors;
    }
}
