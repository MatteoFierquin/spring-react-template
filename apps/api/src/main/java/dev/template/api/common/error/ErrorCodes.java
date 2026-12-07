package dev.template.api.common.error;

/** Generic error codes. Domain codes live next to their domain (e.g. {@code AuthErrors}). */
public final class ErrorCodes {

    public static final String VALIDATION_FAILED = "validation.failed";
    public static final String MALFORMED_REQUEST = "request.malformed";
    public static final String METHOD_NOT_ALLOWED = "request.method_not_allowed";
    public static final String UNSUPPORTED_MEDIA_TYPE = "request.unsupported_media_type";
    public static final String NOT_FOUND = "resource.not_found";
    public static final String CONFLICT = "resource.conflict";
    public static final String UNAUTHENTICATED = "auth.unauthenticated";
    public static final String FORBIDDEN = "auth.forbidden";
    public static final String INTERNAL = "server.error";

    private ErrorCodes() {}

    /** Fallback code for a status when no specific code was given. */
    public static String forStatus(int status) {
        return switch (status) {
            case 400 -> MALFORMED_REQUEST;
            case 401 -> UNAUTHENTICATED;
            case 403 -> FORBIDDEN;
            case 404 -> NOT_FOUND;
            case 405 -> METHOD_NOT_ALLOWED;
            case 409 -> CONFLICT;
            case 415 -> UNSUPPORTED_MEDIA_TYPE;
            default -> status >= 500 ? INTERNAL : "request.error";
        };
    }
}
