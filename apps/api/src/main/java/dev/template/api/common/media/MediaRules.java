package dev.template.api.common.media;

import java.util.Set;
import org.springframework.util.unit.DataSize;

/**
 * Declarative collection rules: {@code MediaRules.create().singleFile().accepts("image/jpeg").maxSize(DataSize.ofMegabytes(5))}.
 */
public final class MediaRules {

    private boolean singleFile;
    private Set<String> accepted = Set.of();
    private DataSize maxSize = DataSize.ofMegabytes(10);

    private MediaRules() {}

    public static MediaRules create() {
        return new MediaRules();
    }

    /** Adding a file replaces the previous one. */
    public MediaRules singleFile() {
        this.singleFile = true;
        return this;
    }

    /** Accepted MIME types; {@code image/*} style wildcards allowed. Empty = anything. */
    public MediaRules accepts(String... mimeTypes) {
        this.accepted = Set.of(mimeTypes);
        return this;
    }

    public MediaRules maxSize(DataSize maxSize) {
        this.maxSize = maxSize;
        return this;
    }

    public boolean isSingleFile() {
        return singleFile;
    }

    public DataSize getMaxSize() {
        return maxSize;
    }

    public boolean isAccepted(String mimeType) {
        if (accepted.isEmpty()) return true;
        if (mimeType == null) return false;
        String type = mimeType.split(";")[0].trim().toLowerCase();
        return accepted.stream()
                .anyMatch(a -> a.equals(type) || (a.endsWith("/*") && type.startsWith(a.substring(0, a.length() - 1))));
    }
}
