package dev.template.api.example;

import dev.template.api.common.media.MediaResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.UUID;

public final class NoteDtos {

    private NoteDtos() {}

    /** Create and full update (PUT) share the same shape. */
    @Schema(name = "NoteInput")
    public record NoteRequest(
            @NotBlank @Size(min = 1, max = 200) String title,
            @Size(max = 20_000) String content) {}

    @Schema(name = "Note")
    public record NoteResponse(
            @Schema(requiredMode = RequiredMode.REQUIRED) UUID id,
            @Schema(requiredMode = RequiredMode.REQUIRED) UUID ownerId,
            @Schema(requiredMode = RequiredMode.REQUIRED) String title,
            @Schema(requiredMode = RequiredMode.REQUIRED) String content,
            @Schema(description = "Cover image, if any") MediaResponse cover,
            @Schema(requiredMode = RequiredMode.REQUIRED) Instant createdAt,
            @Schema(requiredMode = RequiredMode.REQUIRED) Instant updatedAt) {}

    @Schema(name = "NoteStats")
    public record NoteStats(
            @Schema(requiredMode = RequiredMode.REQUIRED) long count) {}
}
