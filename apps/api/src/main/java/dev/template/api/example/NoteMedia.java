package dev.template.api.example;

import dev.template.api.common.media.MediaCollection;
import dev.template.api.common.media.MediaRules;
import org.springframework.util.unit.DataSize;

/** Media collections of a note. The enum name (lowercased) is stored: never rename a constant. */
public enum NoteMedia implements MediaCollection {
    COVER(MediaRules.create()
            .singleFile()
            .accepts("image/jpeg", "image/png", "image/webp", "image/heic")
            .maxSize(DataSize.ofMegabytes(10)));

    private final MediaRules rules;

    NoteMedia(MediaRules rules) {
        this.rules = rules;
    }

    @Override
    public MediaRules rules() {
        return rules;
    }
}
