package dev.template.api.common.media;

import java.util.UUID;

/** An entity that owns media (the {@code HasMedia} of spatie/laravel-medialibrary). */
public interface HasMedia {

    /** Stable owner type stored in {@code media.owner_type}, e.g. {@code "note"}. Never rename it. */
    String mediaOwnerType();

    UUID getId();
}
