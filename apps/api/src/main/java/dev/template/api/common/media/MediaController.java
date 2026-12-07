package dev.template.api.common.media;

import dev.template.api.common.security.CurrentUser;
import dev.template.api.common.security.UserPrincipal;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Generic presigned upload flow, for any owner type that registered a {@link MediaOwnerResolver}. */
@RestController
@RequestMapping("/api/v1/media")
@Tag(name = "media")
public class MediaController {

    public record PrepareUploadRequest(
            @NotBlank String ownerType,
            @NotNull UUID ownerId,
            @NotBlank String collection,
            @NotBlank String contentType,
            @Positive long size,
            @Size(max = 255) String fileName) {}

    public record PendingUploadResponse(
            @Schema(requiredMode = RequiredMode.REQUIRED) UUID mediaId,
            @Schema(requiredMode = RequiredMode.REQUIRED) String uploadUrl,

            @Schema(requiredMode = RequiredMode.REQUIRED, description = "Always PUT")
            String method,

            @Schema(requiredMode = RequiredMode.REQUIRED, description = "Headers to send with the PUT")
            Map<String, String> headers,

            @Schema(requiredMode = RequiredMode.REQUIRED) Instant expiresAt) {}

    private final MediaService media;
    private final MediaOwners owners;
    private final MediaMapper mapper;

    public MediaController(MediaService media, MediaOwners owners, MediaMapper mapper) {
        this.media = media;
        this.owners = owners;
        this.mapper = mapper;
    }

    @PostMapping("/uploads")
    @Operation(operationId = "prepareMediaUpload", summary = "Get a presigned URL to upload a file to S3")
    public PendingUploadResponse prepare(@Valid @RequestBody PrepareUploadRequest body) {
        MediaOwnerResolver resolver = owners.resolver(body.ownerType());
        MediaCollection collection = owners.collection(resolver, body.collection());
        HasMedia owner = resolver.resolveEditable(body.ownerId(), CurrentUser.get());
        var pending = media.prepareUpload(owner, collection, body.contentType(), body.size(), body.fileName());
        return new PendingUploadResponse(
                pending.mediaId(),
                pending.upload().url(),
                "PUT",
                pending.upload().headers(),
                pending.upload().expiresAt());
    }

    @PostMapping("/{id}/confirm")
    @Operation(operationId = "confirmMediaUpload", summary = "Validate the uploaded file and attach it")
    public MediaResponse confirm(@PathVariable UUID id) {
        Media pending = media.get(id);
        MediaCollection collection = authorize(pending, CurrentUser.get());
        return mapper.toResponse(media.confirm(id, collection));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "deleteMedia")
    public void delete(@PathVariable UUID id) {
        Media m = media.get(id);
        authorize(m, CurrentUser.get());
        media.delete(m);
    }

    private MediaCollection authorize(Media m, UserPrincipal principal) {
        MediaOwnerResolver resolver = owners.resolver(m.getOwnerType());
        resolver.resolveEditable(m.getOwnerId(), principal);
        return owners.collection(resolver, m.getCollection());
    }
}
