package dev.template.api.user;

import java.util.EnumSet;
import java.util.Set;

/** Roles and the permissions they grant (the mapping lives in code, not in the database). */
@io.swagger.v3.oas.annotations.media.Schema(enumAsRef = true)
public enum Role {
    USER(EnumSet.noneOf(Permission.class)),
    ADMIN(EnumSet.allOf(Permission.class));

    private final Set<Permission> permissions;

    Role(Set<Permission> permissions) {
        this.permissions = permissions;
    }

    public Set<Permission> permissions() {
        return permissions;
    }

    public String authority() {
        return "ROLE_" + name();
    }
}
