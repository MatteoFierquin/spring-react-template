package dev.template.api.common.media;

import dev.template.api.common.storage.StorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * Deletes S3 objects only after the database commit: a rolled-back transaction never loses a file.
 * A failure here leaves an orphan object, never a row pointing to nothing.
 */
@Component
class MediaStorageCleaner {

    private static final Logger log = LoggerFactory.getLogger(MediaStorageCleaner.class);

    private final StorageService storage;

    MediaStorageCleaner(StorageService storage) {
        this.storage = storage;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    void onDeleted(MediaObjectsDeleted event) {
        if (event.storageKeys().isEmpty()) return;
        try {
            storage.deleteAll(event.storageKeys());
        } catch (RuntimeException e) {
            log.warn(
                    "Could not delete {} media objects (orphans left in storage)",
                    event.storageKeys().size(),
                    e);
        }
    }
}
