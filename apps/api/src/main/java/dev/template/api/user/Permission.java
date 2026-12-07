package dev.template.api.user;

/**
 * Fine-grained permissions, checked with {@code @PreAuthorize("hasAuthority('users.manage')")}.
 * The value is the authority string.
 */
public enum Permission {
    USERS_MANAGE("users.manage"),
    AUDIT_READ("audit.read"),
    NOTES_READ_ANY("notes.read_any"),
    JOBS_DASHBOARD("jobs.dashboard");

    private final String value;

    Permission(String value) {
        this.value = value;
    }

    public String value() {
        return value;
    }
}
