package dev.template.api.example;

import dev.template.api.common.media.HasMedia;
import dev.template.api.common.web.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "notes")
public class Note extends BaseEntity implements HasMedia {

    public static final String MEDIA_OWNER_TYPE = "note";

    @Column(name = "owner_id", nullable = false, updatable = false)
    private UUID ownerId;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false)
    private String content = "";

    protected Note() {}

    public Note(UUID ownerId, String title, String content) {
        this.ownerId = ownerId;
        this.title = title;
        this.content = content == null ? "" : content;
    }

    @Override
    public String mediaOwnerType() {
        return MEDIA_OWNER_TYPE;
    }

    public void update(String title, String content) {
        this.title = title;
        this.content = content == null ? "" : content;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public String getTitle() {
        return title;
    }

    public String getContent() {
        return content;
    }
}
