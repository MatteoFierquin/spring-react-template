package dev.template.api.common.media;

/**
 * A named collection of media, implemented by an enum per domain:
 *
 * <pre>{@code
 * enum NoteMedia implements MediaCollection {
 *     COVER(MediaRules.create().singleFile().accepts("image/*").maxSize(DataSize.ofMegabytes(5)));
 *     ...
 * }
 * }</pre>
 */
public interface MediaCollection {

    /** Stored in {@code media.collection} (lowercased enum name by default). */
    default String collectionName() {
        return name().toLowerCase();
    }

    String name();

    MediaRules rules();
}
