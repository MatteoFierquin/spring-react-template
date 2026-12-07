package dev.template.api.example;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.template.api.common.storage.StorageService;
import dev.template.api.support.IntegrationTest;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.Map;
import org.instancio.Instancio;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import tools.jackson.databind.JsonNode;

class NoteTest extends IntegrationTest {

    private static final byte[] JPEG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 16, 'J', 'F', 'I', 'F'};

    @Autowired
    private StorageService storage;

    private final HttpClient http = HttpClient.newHttpClient();

    private JsonNode createNote(TestSession s, String title, String content) throws Exception {
        return postJson("/api/v1/notes", Map.of("title", title, "content", content), 201, s.accessToken());
    }

    private JsonNode getJson(String path, TestSession s) throws Exception {
        return json.readTree(mvc.perform(get(path).with(bearer(s)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString());
    }

    /** prepare → PUT to S3 → confirm, as the mobile and web apps do. */
    private JsonNode uploadCover(TestSession s, String noteId) throws Exception {
        JsonNode pending = postJson(
                "/api/v1/media/uploads",
                Map.of(
                        "ownerType", "note",
                        "ownerId", noteId,
                        "collection", "cover",
                        "contentType", "image/jpeg",
                        "size", JPEG.length,
                        "fileName", "cover.jpg"),
                200,
                s.accessToken());
        HttpResponse<Void> put = http.send(
                HttpRequest.newBuilder(URI.create(pending.get("uploadUrl").asString()))
                        .header("Content-Type", "image/jpeg")
                        .PUT(HttpRequest.BodyPublishers.ofByteArray(JPEG))
                        .build(),
                HttpResponse.BodyHandlers.discarding());
        assertThat(put.statusCode()).isEqualTo(200);
        return postJson(
                "/api/v1/media/" + pending.get("mediaId").asString() + "/confirm", Map.of(), 200, s.accessToken());
    }

    @Test
    void crud() throws Exception {
        TestSession s = register("notes@example.com");

        JsonNode created = createNote(s, "  Groceries ", "milk, eggs");
        String id = created.get("id").asString();
        assertThat(created.get("title").asString()).isEqualTo("Groceries");
        assertThat(created.get("ownerId").asString()).isEqualTo(s.userId().toString());
        assertThat(created.get("cover").isNull()).isTrue();

        assertThat(getJson("/api/v1/notes/" + id, s).get("content").asString()).isEqualTo("milk, eggs");

        mvc.perform(put("/api/v1/notes/" + id)
                        .with(bearer(s))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Shopping\",\"content\":\"bread\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Shopping"));

        mvc.perform(delete("/api/v1/notes/" + id).with(bearer(s))).andExpect(status().isNoContent());
        mvc.perform(get("/api/v1/notes/" + id).with(bearer(s)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("note.not_found"));
    }

    @Test
    void validation() throws Exception {
        TestSession s = register("invalid-note@example.com");
        JsonNode body = postJson("/api/v1/notes", Map.of("title", "", "content", "x"), 400, s.accessToken());
        assertThat(body.get("errors").get("title").get(0).asString()).isEqualTo("not_blank");
        body = postJson("/api/v1/notes", Map.of("title", "x".repeat(201)), 400, s.accessToken());
        assertThat(body.get("errors").get("title").get(0).asString()).isEqualTo("size");
    }

    @Test
    void paginatedListWithSearchAndSort() throws Exception {
        TestSession s = register("list@example.com");
        TestSession other = register("list-other@example.com");
        for (String title : new String[] {"banana", "apple", "cherry", "apple pie"}) {
            createNote(s, title, Instancio.create(String.class));
        }
        createNote(other, "apple of someone else", "");

        JsonNode page = getJson("/api/v1/notes?size=3&sort=title", s);
        assertThat(page.get("page").get("totalElements").asInt()).isEqualTo(4);
        assertThat(page.get("page").get("totalPages").asInt()).isEqualTo(2);
        assertThat(page.get("items").get(0).get("title").asString()).isEqualTo("apple");
        assertThat(page.get("items").size()).isEqualTo(3);

        JsonNode search = getJson("/api/v1/notes?q=APPLE&sort=-title", s);
        assertThat(search.get("items").size()).isEqualTo(2);
        assertThat(search.get("items").get(0).get("title").asString()).isEqualTo("apple pie");
    }

    @Test
    void onlyTheOwnerCanReadOrChangeANote() throws Exception {
        TestSession owner = register("owner@example.com");
        TestSession intruder = register("intruder@example.com");
        String id = createNote(owner, "secret", "").get("id").asString();

        mvc.perform(get("/api/v1/notes/" + id).with(bearer(intruder)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("auth.forbidden"));
        mvc.perform(put("/api/v1/notes/" + id)
                        .with(bearer(intruder))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"hacked\"}"))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/v1/notes/" + id).with(bearer(intruder))).andExpect(status().isForbidden());
        postJson(
                "/api/v1/media/uploads",
                Map.of(
                        "ownerType",
                        "note",
                        "ownerId",
                        id,
                        "collection",
                        "cover",
                        "contentType",
                        "image/jpeg",
                        "size",
                        10),
                403,
                intruder.accessToken());

        // Admins (notes.read_any) can read, not edit.
        TestSession admin = registerAdmin("note-admin@example.com");
        mvc.perform(get("/api/v1/notes/" + id).with(bearer(admin))).andExpect(status().isOk());
        mvc.perform(delete("/api/v1/notes/" + id).with(bearer(admin))).andExpect(status().isForbidden());
        assertThat(getJson("/api/v1/admin/notes", admin)
                        .get("page")
                        .get("totalElements")
                        .asInt())
                .isEqualTo(1);
    }

    @Test
    void coverUploadReplaceAndRemove() throws Exception {
        TestSession s = register("cover@example.com");
        String id = createNote(s, "with cover", "").get("id").asString();

        JsonNode first = uploadCover(s, id);
        JsonNode note = getJson("/api/v1/notes/" + id, s);
        assertThat(note.get("cover").get("id").asString())
                .isEqualTo(first.get("id").asString());
        assertThat(note.get("cover").get("url").asString()).contains("X-Amz-Signature");
        assertThat(getJson("/api/v1/notes", s)
                        .get("items")
                        .get(0)
                        .get("cover")
                        .get("id")
                        .asString())
                .isEqualTo(first.get("id").asString());

        JsonNode second = uploadCover(s, id);
        assertThat(getJson("/api/v1/notes/" + id, s).get("cover").get("id").asString())
                .isEqualTo(second.get("id").asString());
        assertThat(jdbc.queryForObject("select count(*) from media", Integer.class))
                .isEqualTo(1);

        mvc.perform(delete("/api/v1/notes/" + id + "/cover").with(bearer(s))).andExpect(status().isNoContent());
        assertThat(getJson("/api/v1/notes/" + id, s).get("cover").isNull()).isTrue();
    }

    @Test
    void deletingANoteOrItsOwnerDeletesTheFiles() throws Exception {
        TestSession s = register("cleanup@example.com");
        String id1 = createNote(s, "one", "").get("id").asString();
        String id2 = createNote(s, "two", "").get("id").asString();
        uploadCover(s, id1);
        uploadCover(s, id2);
        String key1 = jdbc.queryForObject("select storage_key from media where owner_id = ?::uuid", String.class, id1);
        String key2 = jdbc.queryForObject("select storage_key from media where owner_id = ?::uuid", String.class, id2);

        mvc.perform(delete("/api/v1/notes/" + id1).with(bearer(s))).andExpect(status().isNoContent());
        assertThat(storage.head(key1)).isEmpty();
        assertThat(storage.head(key2)).isPresent();

        mvc.perform(delete("/api/v1/me")
                        .with(bearer(s))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isNoContent());
        assertThat(storage.head(key2)).isEmpty();
        assertThat(jdbc.queryForObject("select count(*) from notes", Integer.class))
                .isZero();
        assertThat(jdbc.queryForObject("select count(*) from media", Integer.class))
                .isZero();
    }

    @Test
    void statsAreCachedAndEvicted() throws Exception {
        TestSession s = register("stats@example.com");
        assertThat(getJson("/api/v1/notes/stats", s).get("count").asInt()).isZero();

        String id = createNote(s, "counted", "").get("id").asString();
        assertThat(getJson("/api/v1/notes/stats", s).get("count").asInt()).isEqualTo(1);

        // Written behind the service's back: the cached value is served.
        jdbc.update("delete from notes where id = ?::uuid", id);
        assertThat(getJson("/api/v1/notes/stats", s).get("count").asInt()).isEqualTo(1);

        createNote(s, "evicts", "");
        assertThat(getJson("/api/v1/notes/stats", s).get("count").asInt()).isEqualTo(1);
    }
}
