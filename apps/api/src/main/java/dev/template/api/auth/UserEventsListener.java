package dev.template.api.auth;

import dev.template.api.user.UserEvents;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/** Keeps auth state consistent with user changes. */
@Component
class UserEventsListener {

    private final AuthTokenService tokens;

    UserEventsListener(AuthTokenService tokens) {
        this.tokens = tokens;
    }

    @EventListener
    void onRolesChanged(UserEvents.RolesChanged event) {
        tokens.evictUser(event.userId());
    }

    /** Sessions and tokens go with the user (ON DELETE CASCADE); only the cache needs clearing. */
    @EventListener
    void onDeleting(UserEvents.Deleting event) {
        tokens.evictUser(event.userId());
    }
}
