package dev.template.api.common.media;

import dev.template.api.common.web.IdEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "media")
public class Media extends IdEntity {

    @Column(name = "owner_type", nullable = false)
    private String ownerType;

    @Column(name = "owner_id", nullable = false)
    private UUID ownerId;

    @Column(nullable = false)
    private String collection;

    @Column(name = "storage_key", nullable = false)
    private String storageKey;

    @Column(name = "file_name", nullable = false)
    private String fileName;

    @Column(name = "mime_type", nullable = false)
    private String mimeType;

    @Column(nullable = false)
    private long size;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MediaStatus status;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "custom_properties", nullable = false)
    private Map<String, Object> customProperties = new HashMap<>();

    @Column(nullable = false)
    private int position;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Media() {}

    Media(
            HasMedia owner,
            String collection,
            String fileName,
            String mimeType,
            long size,
            MediaStatus status,
            Instant now) {
        this.ownerType = owner.mediaOwnerType();
        this.ownerId = owner.getId();
        this.collection = collection;
        this.fileName = fileName;
        this.mimeType = mimeType;
        this.size = size;
        this.status = status;
        this.createdAt = now;
        this.storageKey = ownerType + "/" + ownerId + "/" + collection + "/" + getId() + "/" + fileName;
    }

    void markReady(long actualSize, int position) {
        this.status = MediaStatus.READY;
        this.size = actualSize;
        this.position = position;
    }

    public String getOwnerType() {
        return ownerType;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public String getCollection() {
        return collection;
    }

    public String getStorageKey() {
        return storageKey;
    }

    public String getFileName() {
        return fileName;
    }

    public String getMimeType() {
        return mimeType;
    }

    public long getSize() {
        return size;
    }

    public MediaStatus getStatus() {
        return status;
    }

    public Map<String, Object> getCustomProperties() {
        return customProperties;
    }

    public void setCustomProperty(String name, Object value) {
        customProperties.put(name, value);
    }

    public int getPosition() {
        return position;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
