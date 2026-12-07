package dev.template.api.example;

import dev.template.api.common.error.ApiException;
import dev.template.api.common.media.Media;
import dev.template.api.common.media.MediaService;
import dev.template.api.common.web.PageRequests;
import dev.template.api.common.web.PageResponse;
import dev.template.api.example.NoteDtos.NoteRequest;
import dev.template.api.example.NoteDtos.NoteResponse;
import dev.template.api.example.NoteDtos.NoteStats;
import dev.template.api.user.UserEvents;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NoteService {

    public static final String NOT_FOUND = "note.not_found";
    static final String STATS_CACHE = "note-stats";
    private static final Set<String> SORTS = Set.of("createdAt", "updatedAt", "title");

    private final NoteRepository notes;
    private final NoteMapper mapper;
    private final MediaService media;

    public NoteService(NoteRepository notes, NoteMapper mapper, MediaService media) {
        this.notes = notes;
        this.mapper = mapper;
        this.media = media;
    }

    /** {@code ownerId} null = every note (admin). */
    @Transactional(readOnly = true)
    public PageResponse<NoteResponse> list(UUID ownerId, String q, int page, int size, String sort) {
        Specification<Note> spec = (root, query, cb) -> cb.conjunction();
        if (ownerId != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("ownerId"), ownerId));
        }
        if (q != null && !q.isBlank()) {
            String like = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) ->
                    cb.or(cb.like(cb.lower(root.get("title")), like), cb.like(cb.lower(root.get("content")), like)));
        }
        Page<Note> result = notes.findAll(spec, PageRequests.of(page, size, sort, SORTS, "-createdAt"));
        // One query for all covers of the page, not one per note.
        List<UUID> ids = result.getContent().stream().map(Note::getId).toList();
        Map<UUID, Media> covers = media.firstForOwners(Note.MEDIA_OWNER_TYPE, ids, NoteMedia.COVER);
        return PageResponse.of(result, note -> mapper.toResponse(note, covers.get(note.getId())));
    }

    @Transactional(readOnly = true)
    public NoteResponse get(UUID id) {
        return toResponse(find(id));
    }

    @Transactional
    @CacheEvict(value = STATS_CACHE, key = "#ownerId")
    public NoteResponse create(UUID ownerId, NoteRequest request) {
        Note note = notes.save(new Note(ownerId, request.title().trim(), request.content()));
        return mapper.toResponse(note, null);
    }

    @Transactional
    public NoteResponse update(UUID id, NoteRequest request) {
        Note note = find(id);
        note.update(request.title().trim(), request.content());
        notes.saveAndFlush(note); // refresh updatedAt in the response
        return toResponse(note);
    }

    @Transactional
    @CacheEvict(value = STATS_CACHE, key = "#ownerId")
    public void delete(UUID ownerId, UUID id) {
        Note note = find(id);
        media.deleteAllFor(note);
        notes.delete(note);
    }

    @Transactional
    public void removeCover(UUID id) {
        media.clear(find(id), NoteMedia.COVER);
    }

    /** @Cacheable example: evicted when a note is created or deleted. */
    @Cacheable(value = STATS_CACHE, key = "#ownerId")
    @Transactional(readOnly = true)
    public NoteStats stats(UUID ownerId) {
        return new NoteStats(notes.countByOwnerId(ownerId));
    }

    Note find(UUID id) {
        return notes.findById(id).orElseThrow(() -> ApiException.notFound(NOT_FOUND));
    }

    /** Rows go with the user (ON DELETE CASCADE); their files must be deleted explicitly. */
    @EventListener
    @CacheEvict(value = STATS_CACHE, key = "#event.userId()")
    public void onUserDeleting(UserEvents.Deleting event) {
        notes.findIdsByOwnerId(event.userId()).forEach(id -> media.deleteAllFor(Note.MEDIA_OWNER_TYPE, id));
    }

    private NoteResponse toResponse(Note note) {
        return mapper.toResponse(note, media.first(note, NoteMedia.COVER).orElse(null));
    }
}
