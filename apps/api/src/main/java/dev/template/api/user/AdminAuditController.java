package dev.template.api.user;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.javers.core.Javers;
import org.javers.core.metamodel.object.CdoSnapshot;
import org.javers.core.metamodel.object.InstanceId;
import org.javers.repository.jql.JqlQuery;
import org.javers.repository.jql.QueryBuilder;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Read-only JaVers journal (the equivalent of an activity log). To audit another entity: annotate its
 * repository with {@code @JaversSpringDataAuditable} and add it to {@link #TYPES}.
 */
@RestController
@RequestMapping("/api/v1/admin/audit")
@Tag(name = "admin-audit")
@PreAuthorize("hasAuthority('audit.read')")
@Validated
public class AdminAuditController {

    static final Map<String, Class<?>> TYPES = Map.of("User", User.class);

    @Schema(enumAsRef = true)
    public enum AuditEntityType {
        User
    }

    public record AuditEntry(
            @Schema(requiredMode = RequiredMode.REQUIRED) String id,
            @Schema(requiredMode = RequiredMode.REQUIRED) String author,
            @Schema(requiredMode = RequiredMode.REQUIRED) Instant committedAt,
            @Schema(requiredMode = RequiredMode.REQUIRED) String entityType,
            @Schema(requiredMode = RequiredMode.REQUIRED) String entityId,

            @Schema(requiredMode = RequiredMode.REQUIRED, description = "INITIAL, UPDATE or TERMINAL")
            String type,

            @Schema(requiredMode = RequiredMode.REQUIRED) List<String> changedProperties,
            @Schema(requiredMode = RequiredMode.REQUIRED) Map<String, String> state) {}

    private final Javers javers;

    public AdminAuditController(Javers javers) {
        this.javers = javers;
    }

    @GetMapping
    @Operation(operationId = "adminListAudit", summary = "Audit journal, newest first")
    public List<AuditEntry> list(
            @RequestParam(required = false) AuditEntityType entityType,
            @RequestParam(required = false) UUID entityId,
            @RequestParam(defaultValue = "0") @Min(0) int skip,
            @RequestParam(defaultValue = "50") @Min(1) @Max(200) int limit) {
        QueryBuilder query;
        if (entityType != null && entityId != null) {
            query = QueryBuilder.byInstanceId(entityId, TYPES.get(entityType.name()));
        } else if (entityType != null) {
            query = QueryBuilder.byClass(TYPES.get(entityType.name()));
        } else {
            query = QueryBuilder.anyDomainObject();
        }
        JqlQuery jql = query.skip(skip).limit(limit).build();
        return javers.findSnapshots(jql).stream()
                .map(AdminAuditController::toEntry)
                .toList();
    }

    private static AuditEntry toEntry(CdoSnapshot snapshot) {
        String typeName = snapshot.getGlobalId().getTypeName();
        String entityType = typeName.substring(typeName.lastIndexOf('.') + 1);
        String entityId = snapshot.getGlobalId() instanceof InstanceId id
                ? String.valueOf(id.getCdoId())
                : snapshot.getGlobalId().value();
        Map<String, String> state = new LinkedHashMap<>();
        snapshot.getState()
                .getPropertyNames()
                .forEach(name -> state.put(name, String.valueOf(snapshot.getPropertyValue(name))));
        return new AuditEntry(
                snapshot.getCommitId().value() + ":" + snapshot.getGlobalId().value(),
                snapshot.getCommitMetadata().getAuthor(),
                snapshot.getCommitMetadata().getCommitDateInstant(),
                entityType,
                entityId,
                snapshot.getType().name(),
                snapshot.getChanged(),
                state);
    }
}
