package dev.template.api.example;

import dev.template.api.common.error.ApiException;
import dev.template.api.common.error.ErrorCodes;
import dev.template.api.common.media.HasMedia;
import dev.template.api.common.media.MediaCollection;
import dev.template.api.common.media.MediaOwnerResolver;
import dev.template.api.common.security.UserPrincipal;
import java.util.UUID;
import org.springframework.stereotype.Component;

/** Plugs notes into the generic {@code /media} upload endpoints. */
@Component
class NoteMediaOwner implements MediaOwnerResolver {

    private final NoteService notes;
    private final NoteAccess access;

    NoteMediaOwner(NoteService notes, NoteAccess access) {
        this.notes = notes;
        this.access = access;
    }

    @Override
    public String ownerType() {
        return Note.MEDIA_OWNER_TYPE;
    }

    @Override
    public MediaCollection[] collections() {
        return NoteMedia.values();
    }

    @Override
    public HasMedia resolveEditable(UUID ownerId, UserPrincipal principal) {
        Note note = notes.find(ownerId);
        if (!access.canEdit(ownerId, principal)) throw ApiException.forbidden(ErrorCodes.FORBIDDEN);
        return note;
    }
}
