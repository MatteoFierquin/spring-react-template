package dev.template.api.common.media;

import dev.template.api.common.config.StorageProperties;
import dev.template.api.common.storage.StorageService;
import java.time.Clock;
import java.time.Instant;
import org.mapstruct.Named;
import org.springframework.stereotype.Component;

/** Used by MapStruct mappers ({@code uses = MediaUrlResolver.class}) to sign media URLs. */
@Component
public class MediaUrlResolver {

    private final StorageService storage;
    private final StorageProperties props;
    private final Clock clock;

    public MediaUrlResolver(StorageService storage, StorageProperties props, Clock clock) {
        this.storage = storage;
        this.props = props;
        this.clock = clock;
    }

    @Named("mediaUrl")
    public String url(Media media) {
        return storage.presignGet(media.getStorageKey(), props.downloadUrlTtl(), null);
    }

    @Named("mediaUrlExpiresAt")
    public Instant expiresAt(Media media) {
        return clock.instant().plus(props.downloadUrlTtl());
    }
}
