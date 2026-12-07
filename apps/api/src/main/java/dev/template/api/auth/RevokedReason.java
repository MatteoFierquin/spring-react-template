package dev.template.api.auth;

public enum RevokedReason {
    LOGOUT,
    REVOKED_BY_USER,
    LOGOUT_OTHERS,
    PASSWORD_RESET,
    REUSE_DETECTED,
    EXPIRED,
    ADMIN,
    ACCOUNT_DELETED
}
