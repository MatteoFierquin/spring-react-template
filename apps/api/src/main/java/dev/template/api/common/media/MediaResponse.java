package dev.template.api.common.media;

import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import java.time.Instant;
import java.util.UUID;

@Schema(name = "Media")
public record MediaResponse(
        @Schema(requiredMode = RequiredMode.REQUIRED) UUID id,

        @Schema(requiredMode = RequiredMode.REQUIRED, description = "Signed URL, valid until expiresAt")
        String url,

        @Schema(requiredMode = RequiredMode.REQUIRED) String fileName,
        @Schema(requiredMode = RequiredMode.REQUIRED) String mimeType,
        @Schema(requiredMode = RequiredMode.REQUIRED) long size,
        @Schema(requiredMode = RequiredMode.REQUIRED) Instant expiresAt) {}
