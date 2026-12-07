package dev.template.api.common.media;

import dev.template.api.common.config.MediaProperties;
import dev.template.api.common.error.ApiException;
import dev.template.api.common.storage.StorageService;
import dev.template.api.common.storage.StorageService.PresignedUpload;
import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

/**
 * Media library. Two ways in:
 *
 * <ul>
 *   <li>presigned upload (mobile/web): {@link #prepareUpload} → client PUTs to S3 → {@link #confirm};
 *   <li>server side: {@link #addFromMultipart}, {@link #addFromBytes}.
 * </ul>
 *
 * S3 deletions happen after commit; uploads made by a transaction that rolls back are removed.
 */
@Service
public class MediaService {

    public record PendingUpload(UUID mediaId, PresignedUpload upload) {}

    private final MediaRepository media;
    private final StorageService storage;
    private final ApplicationEventPublisher events;
    private final MediaProperties props;
    private final Clock clock;

    public MediaService(
            MediaRepository media,
            StorageService storage,
            ApplicationEventPublisher events,
            MediaProperties props,
            Clock clock) {
        this.media = media;
        this.storage = storage;
        this.events = events;
        this.props = props;
        this.clock = clock;
    }

    @Transactional
    public PendingUpload prepareUpload(
            HasMedia owner, MediaCollection collection, String contentType, long size, String fileName) {
        validate(collection, contentType, size);
        Media pending = media.save(new Media(
                owner,
                collection.collectionName(),
                sanitize(fileName),
                contentType,
                size,
                MediaStatus.PENDING,
                clock.instant()));
        PresignedUpload upload = storage.presignPut(pending.getStorageKey(), contentType, size, null);
        return new PendingUpload(pending.getId(), upload);
    }

    /** Checks what actually landed in S3, then makes the media visible. A bad upload is deleted (committed). */
    @Transactional(noRollbackFor = ApiException.class)
    public Media confirm(UUID mediaId, MediaCollection collection) {
        Media pending = get(mediaId);
        if (pending.getStatus() == MediaStatus.READY) return pending;
        var object = storage.head(pending.getStorageKey())
                .orElseThrow(() -> ApiException.badRequest(MediaErrors.UPLOAD_MISSING));
        boolean valid = object.size() <= collection.rules().getMaxSize().toBytes()
                && collection.rules().isAccepted(object.contentType())
                && object.size() == pending.getSize();
        if (!valid) {
            deleteRows(List.of(pending));
            throw ApiException.badRequest(MediaErrors.UPLOAD_MISMATCH);
        }
        return makeReady(pending, object.size(), collection);
    }

    @Transactional
    public Media addFromMultipart(HasMedia owner, MediaCollection collection, MultipartFile file) {
        try {
            return addFromBytes(owner, collection, file.getBytes(), file.getContentType(), file.getOriginalFilename());
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    @Transactional
    public Media addFromBytes(
            HasMedia owner, MediaCollection collection, byte[] bytes, String contentType, String fileName) {
        validate(collection, contentType, bytes.length);
        Media created = media.save(new Media(
                owner,
                collection.collectionName(),
                sanitize(fileName),
                contentType,
                bytes.length,
                MediaStatus.PENDING,
                clock.instant()));
        storage.put(created.getStorageKey(), bytes, contentType);
        deleteObjectOnRollback(created.getStorageKey());
        return makeReady(created, bytes.length, collection);
    }

    @Transactional(readOnly = true)
    public Optional<Media> first(HasMedia owner, MediaCollection collection) {
        return all(owner, collection).stream().findFirst();
    }

    @Transactional(readOnly = true)
    public List<Media> all(HasMedia owner, MediaCollection collection) {
        return media.findReady(owner.mediaOwnerType(), owner.getId(), collection.collectionName());
    }

    /** First media of a collection for many owners at once (avoids N+1 in lists). */
    @Transactional(readOnly = true)
    public Map<UUID, Media> firstForOwners(String ownerType, List<UUID> ownerIds, MediaCollection collection) {
        if (ownerIds.isEmpty()) return Map.of();
        return media.findReadyForOwners(ownerType, ownerIds, collection.collectionName()).stream()
                .collect(Collectors.toMap(Media::getOwnerId, Function.identity(), (a, b) -> a));
    }

    public Media get(UUID mediaId) {
        return media.findById(mediaId).orElseThrow(() -> ApiException.notFound(MediaErrors.NOT_FOUND));
    }

    public String temporaryUrl(Media m, Duration ttl) {
        return storage.presignGet(m.getStorageKey(), ttl, null);
    }

    @Transactional
    public void delete(Media m) {
        deleteRows(List.of(m));
    }

    @Transactional
    public void clear(HasMedia owner, MediaCollection collection) {
        deleteRows(media.findReady(owner.mediaOwnerType(), owner.getId(), collection.collectionName()));
    }

    /** Call before deleting the owner. */
    @Transactional
    public void deleteAllFor(HasMedia owner) {
        deleteAllFor(owner.mediaOwnerType(), owner.getId());
    }

    @Transactional
    public void deleteAllFor(String ownerType, UUID ownerId) {
        deleteRows(media.findAllByOwner(ownerType, ownerId));
    }

    /** Presigned uploads never confirmed. */
    @Transactional
    public int purgePending() {
        List<Media> stale = media.findPendingCreatedBefore(clock.instant().minus(props.pendingTtl()));
        deleteRows(stale);
        return stale.size();
    }

    private Media makeReady(Media m, long actualSize, MediaCollection collection) {
        if (collection.rules().isSingleFile()) {
            deleteRows(media.findReady(m.getOwnerType(), m.getOwnerId(), m.getCollection()).stream()
                    .filter(other -> !other.getId().equals(m.getId()))
                    .toList());
        }
        m.markReady(actualSize, media.maxPosition(m.getOwnerType(), m.getOwnerId(), m.getCollection()) + 1);
        return m;
    }

    private void deleteRows(List<Media> rows) {
        if (rows.isEmpty()) return;
        media.deleteAll(rows);
        events.publishEvent(
                new MediaObjectsDeleted(rows.stream().map(Media::getStorageKey).toList()));
    }

    private void deleteObjectOnRollback(String key) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) return;
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                if (status == STATUS_ROLLED_BACK) storage.delete(key);
            }
        });
    }

    private static void validate(MediaCollection collection, String contentType, long size) {
        if (!collection.rules().isAccepted(contentType)) {
            throw ApiException.field("contentType", MediaErrors.NOT_ACCEPTED);
        }
        if (size <= 0 || size > collection.rules().getMaxSize().toBytes()) {
            throw ApiException.field("size", MediaErrors.TOO_LARGE)
                    .withArg("maxSize", collection.rules().getMaxSize().toBytes());
        }
    }

    static String sanitize(String fileName) {
        String base = fileName == null ? "" : fileName.replaceAll(".*[/\\\\]", "");
        base = base.replaceAll("[^A-Za-z0-9._-]", "-").replaceAll("-{2,}", "-");
        if (base.isBlank() || base.matches("[.-]+")) base = "file";
        return base.length() > 100 ? base.substring(base.length() - 100) : base;
    }
}
