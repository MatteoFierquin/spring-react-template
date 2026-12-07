package dev.template.api.example;

import dev.template.api.common.security.UserPrincipal;
import dev.template.api.user.Permission;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Authorization rules of the domain (the Laravel Policy), used from SpEL:
 * {@code @PreAuthorize("@noteAccess.canEdit(#id, principal)")}.
 *
 * <p>An unknown id is allowed through so the service answers 404 rather than 403.
 */
@Component("noteAccess")
public class NoteAccess {

    private final NoteRepository notes;

    public NoteAccess(NoteRepository notes) {
        this.notes = notes;
    }

    @Transactional(readOnly = true)
    public boolean canView(UUID id, UserPrincipal principal) {
        return principal.hasAuthority(Permission.NOTES_READ_ANY.value()) || canEdit(id, principal);
    }

    @Transactional(readOnly = true)
    public boolean canEdit(UUID id, UserPrincipal principal) {
        return notes.findOwnerId(id)
                .map(owner -> owner.equals(principal.userId()))
                .orElse(true);
    }
}
