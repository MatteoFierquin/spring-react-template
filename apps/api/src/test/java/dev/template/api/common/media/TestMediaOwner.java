package dev.template.api.common.media;

import dev.template.api.common.error.ApiException;
import dev.template.api.common.security.UserPrincipal;
import java.util.UUID;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;

/**
 * Test-only owner type (lives in test sources, picked up by component scan): any id is an owner,
 * editable by the user whose id it is.
 */
@Component
class TestMediaOwner implements MediaOwnerResolver {

    enum Collections implements MediaCollection {
        AVATAR(MediaRules.create().singleFile().accepts("image/*").maxSize(DataSize.ofKilobytes(64))),
        DOCS(MediaRules.create().accepts("text/plain", "application/pdf").maxSize(DataSize.ofKilobytes(64)));

        private final MediaRules rules;

        Collections(MediaRules rules) {
            this.rules = rules;
        }

        @Override
        public MediaRules rules() {
            return rules;
        }
    }

    record Owner(UUID getId) implements HasMedia {
        @Override
        public String mediaOwnerType() {
            return "test-owner";
        }
    }

    @Override
    public String ownerType() {
        return "test-owner";
    }

    @Override
    public MediaCollection[] collections() {
        return Collections.values();
    }

    @Override
    public HasMedia resolveEditable(UUID ownerId, UserPrincipal principal) {
        if (!ownerId.equals(principal.userId())) throw ApiException.forbidden("auth.forbidden");
        return new Owner(ownerId);
    }
}
