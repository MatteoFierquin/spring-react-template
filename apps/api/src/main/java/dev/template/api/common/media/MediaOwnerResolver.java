package dev.template.api.common.media;

import dev.template.api.common.security.UserPrincipal;
import java.util.UUID;

/**
 * Lets the generic {@code /media} endpoints work with a domain's entities. One bean per owner type:
 * it loads the owner and checks the caller may modify it (404 / 403 otherwise).
 */
public interface MediaOwnerResolver {

    String ownerType();

    MediaCollection[] collections();

    HasMedia resolveEditable(UUID ownerId, UserPrincipal principal);
}
