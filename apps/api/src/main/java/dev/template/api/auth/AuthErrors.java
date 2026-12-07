package dev.template.api.auth;

/** Stable error codes of the auth domain (translated by the clients). */
public final class AuthErrors {

    public static final String INVALID_CREDENTIALS = "auth.invalid_credentials";
    public static final String TOKEN_INVALID = "auth.token_invalid";
    public static final String REFRESH_INVALID = "auth.refresh_invalid";
    public static final String REFRESH_REUSED = "auth.refresh_reused";
    public static final String SESSION_EXPIRED = "auth.session_expired";
    public static final String SESSION_NOT_FOUND = "auth.session_not_found";
    public static final String CHALLENGE_INVALID = "auth.challenge_invalid";
    public static final String TWO_FACTOR_CODE_INVALID = "auth.two_factor_code_invalid";
    public static final String TWO_FACTOR_ALREADY_ENABLED = "auth.two_factor_already_enabled";
    public static final String TWO_FACTOR_NOT_PENDING = "auth.two_factor_not_pending";
    public static final String TWO_FACTOR_NOT_ENABLED = "auth.two_factor_not_enabled";
    public static final String INVALID_PASSWORD = "auth.invalid_password";
    public static final String RESET_TOKEN_INVALID = "auth.reset_token_invalid";
    public static final String VERIFICATION_TOKEN_INVALID = "auth.verification_token_invalid";
    public static final String EMAIL_ALREADY_VERIFIED = "auth.email_already_verified";

    private AuthErrors() {}
}
