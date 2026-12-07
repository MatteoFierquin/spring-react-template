package dev.template.api.example;

import dev.template.api.common.web.PageResponse;
import dev.template.api.example.NoteDtos.NoteResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/notes")
@Tag(name = "admin-notes")
@PreAuthorize("hasAuthority('notes.read_any')")
public class AdminNoteController {

    private final NoteService notes;

    public AdminNoteController(NoteService notes) {
        this.notes = notes;
    }

    @GetMapping
    @Operation(operationId = "adminListNotes", summary = "Every note (read only)")
    public PageResponse<NoteResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "-createdAt") String sort) {
        return notes.list(null, q, page, size, sort);
    }
}
