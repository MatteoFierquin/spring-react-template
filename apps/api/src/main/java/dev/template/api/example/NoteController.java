package dev.template.api.example;

import dev.template.api.common.security.CurrentUser;
import dev.template.api.common.web.PageResponse;
import dev.template.api.example.NoteDtos.NoteRequest;
import dev.template.api.example.NoteDtos.NoteResponse;
import dev.template.api.example.NoteDtos.NoteStats;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/**
 * The signed-in user's notes. Cover upload goes through the generic media endpoints:
 * {@code POST /media/uploads {ownerType: "note", ownerId, collection: "cover", ...}} → PUT → confirm.
 */
@RestController
@RequestMapping("/api/v1/notes")
@Tag(name = "notes")
public class NoteController {

    private final NoteService notes;

    public NoteController(NoteService notes) {
        this.notes = notes;
    }

    @GetMapping
    @Operation(operationId = "listNotes", summary = "My notes, paginated")
    public PageResponse<NoteResponse> list(
            @Parameter(description = "Search in title and content") @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @Parameter(description = "createdAt, updatedAt or title; prefix with - for descending")
                    @RequestParam(defaultValue = "-createdAt")
                    String sort) {
        return notes.list(CurrentUser.get().userId(), q, page, size, sort);
    }

    @GetMapping("/stats")
    @Operation(operationId = "getNoteStats")
    public NoteStats stats() {
        return notes.stats(CurrentUser.get().userId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(operationId = "createNote")
    public NoteResponse create(@Valid @RequestBody NoteRequest body) {
        return notes.create(CurrentUser.get().userId(), body);
    }

    @GetMapping("/{id}")
    @PreAuthorize("@noteAccess.canView(#id, principal)")
    @Operation(operationId = "getNote")
    public NoteResponse get(@PathVariable UUID id) {
        return notes.get(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("@noteAccess.canEdit(#id, principal)")
    @Operation(operationId = "updateNote")
    public NoteResponse update(@PathVariable UUID id, @Valid @RequestBody NoteRequest body) {
        return notes.update(id, body);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("@noteAccess.canEdit(#id, principal)")
    @Operation(operationId = "deleteNote")
    public void delete(@PathVariable UUID id) {
        notes.delete(CurrentUser.get().userId(), id);
    }

    @DeleteMapping("/{id}/cover")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("@noteAccess.canEdit(#id, principal)")
    @Operation(operationId = "deleteNoteCover")
    public void deleteCover(@PathVariable UUID id) {
        notes.removeCover(id);
    }
}
