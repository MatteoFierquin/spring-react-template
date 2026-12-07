package dev.template.api.user;

import java.util.UUID;

/** Published inside the transaction; other domains react (cache eviction, cleanup of owned data). */
public final class UserEvents {

    private UserEvents() {}

    /** Roles changed: cached authorities must be dropped. */
    public record RolesChanged(UUID userId) {}

    /** About to be deleted (still in the database): delete what the user owns. */
    public record Deleting(UUID userId) {}
}
