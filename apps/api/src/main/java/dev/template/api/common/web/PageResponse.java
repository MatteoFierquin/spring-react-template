package dev.template.api.common.web;

import io.swagger.v3.oas.annotations.media.Schema;
import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;

/** Paginated list: {@code { items, page: { number, size, totalElements, totalPages } }}. */
public record PageResponse<T>(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) List<T> items,
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED) PageMeta page) {

    public record PageMeta(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED, description = "0-based page number")
            int number,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            int size,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            long totalElements,

            @Schema(requiredMode = Schema.RequiredMode.REQUIRED)
            int totalPages) {}

    public static <E, T> PageResponse<T> of(Page<E> page, Function<E, T> mapper) {
        return new PageResponse<>(
                page.getContent().stream().map(mapper).toList(),
                new PageMeta(page.getNumber(), page.getSize(), page.getTotalElements(), page.getTotalPages()));
    }
}
