package dev.template.api.common.web;

import dev.template.api.common.error.ApiException;
import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Builds a {@link Pageable} from explicit query params. {@code sort} is a property name, prefixed
 * with {@code -} for descending ({@code -createdAt}); only whitelisted properties are accepted.
 */
public final class PageRequests {

    public static final int MAX_SIZE = 100;

    private PageRequests() {}

    public static Pageable of(int page, int size, String sort, Set<String> allowedSorts, String defaultSort) {
        String effective = sort == null || sort.isBlank() ? defaultSort : sort;
        boolean desc = effective.startsWith("-");
        String property = desc ? effective.substring(1) : effective;
        if (!allowedSorts.contains(property)) {
            throw ApiException.field("sort", "not_allowed");
        }
        if (page < 0) throw ApiException.field("page", "min");
        if (size < 1 || size > MAX_SIZE) throw ApiException.field("size", "range");
        return PageRequest.of(page, size, Sort.by(desc ? Sort.Direction.DESC : Sort.Direction.ASC, property));
    }
}
