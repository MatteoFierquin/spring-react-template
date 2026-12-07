package dev.template.api.common.media;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.template.api.common.storage.StorageService;
import dev.template.api.support.IntegrationTest;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.JsonNode;

class MediaTest extends IntegrationTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0, 0, 0};

    @Autowired
    private MediaService mediaService;

    @Autowired
    private StorageService storage;

    @Autowired
    private TransactionTemplate tx;

    private final HttpClient http = HttpClient.newHttpClient();

    private JsonNode prepare(TestSession s, String collection, String contentType, long size, int status)
            throws Exception {
        return postJson(
                "/api/v1/media/uploads",
                Map.of(
                        "ownerType",
                        "test-owner",
                        "ownerId",
                        s.userId().toString(),
                        "collection",
                        collection,
                        "contentType",
                        contentType,
                        "size",
                        size,
                        "fileName",
                        "my photo.png"),
                status,
                s.accessToken());
    }

    private int putTo(JsonNode pending, byte[] bytes, String contentType) throws Exception {
        HttpRequest request = HttpRequest.newBuilder(
                        URI.create(pending.get("uploadUrl").asString()))
                .header("Content-Type", contentType)
                .PUT(HttpRequest.BodyPublishers.ofByteArray(bytes))
                .build();
        return http.send(request, HttpResponse.BodyHandlers.discarding()).statusCode();
    }

    private byte[] download(String url) throws Exception {
        HttpResponse<byte[]> response =
                http.send(HttpRequest.newBuilder(URI.create(url)).build(), HttpResponse.BodyHandlers.ofByteArray());
        assertThat(response.statusCode()).isEqualTo(200);
        return response.body();
    }

    @Test
    void presignedUploadConfirmAndSignedDownload() throws Exception {
        TestSession s = register("media@example.com");

        JsonNode pending = prepare(s, "avatar", "image/png", PNG.length, 200);
        assertThat(pending.get("method").asString()).isEqualTo("PUT");
        assertThat(putTo(pending, PNG, "image/png")).isEqualTo(200);

        JsonNode media = postJson(
                "/api/v1/media/" + pending.get("mediaId").asString() + "/confirm", Map.of(), 200, s.accessToken());

        assertThat(media.get("fileName").asString()).isEqualTo("my-photo.png");
        assertThat(media.get("size").asLong()).isEqualTo(PNG.length);
        assertThat(download(media.get("url").asString())).isEqualTo(PNG);
    }

    @Test
    void rejectsWrongTypeOrSizeUpFront() throws Exception {
        TestSession s = register("reject@example.com");

        JsonNode type = prepare(s, "avatar", "application/pdf", 10, 400);
        assertThat(type.get("errors").get("contentType").get(0).asString()).isEqualTo("media.type_not_accepted");
        JsonNode size = prepare(s, "avatar", "image/png", 10_000_000, 400);
        assertThat(size.get("errors").get("size").get(0).asString()).isEqualTo("media.too_large");
        JsonNode collection = prepare(s, "nope", "image/png", 10, 400);
        assertThat(collection.get("errors").get("collection").get(0).asString()).isEqualTo("media.unknown_collection");
    }

    @Test
    void rejectsAnUploadThatDoesNotMatchWhatWasDeclared() throws Exception {
        TestSession s = register("mismatch@example.com");
        JsonNode pending = prepare(s, "avatar", "image/png", PNG.length, 200);
        // The signature covers Content-Type and length: S3 itself refuses a different file.
        assertThat(putTo(pending, "not the same length at all".getBytes(), "image/png"))
                .isGreaterThanOrEqualTo(400);

        // Confirming without a (valid) upload fails.
        mvc.perform(post("/api/v1/media/" + pending.get("mediaId").asString() + "/confirm")
                        .with(bearer(s)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("media.upload_missing"));
    }

    @Test
    void cannotUploadForSomeoneElse() throws Exception {
        TestSession me = register("me-media@example.com");
        TestSession other = register("other-media@example.com");
        JsonNode pending = prepare(other, "avatar", "image/png", PNG.length, 200);

        postJson(
                "/api/v1/media/uploads",
                Map.of(
                        "ownerType", "test-owner",
                        "ownerId", other.userId().toString(),
                        "collection", "avatar",
                        "contentType", "image/png",
                        "size", 10),
                403,
                me.accessToken());
        postJson("/api/v1/media/" + pending.get("mediaId").asString() + "/confirm", Map.of(), 403, me.accessToken());
    }

    @Test
    void singleFileCollectionReplacesThePreviousFile() throws Exception {
        TestMediaOwner.Owner owner = new TestMediaOwner.Owner(UUID.randomUUID());
        Media first = mediaService.addFromBytes(owner, TestMediaOwner.Collections.AVATAR, PNG, "image/png", "a.png");
        Media second = mediaService.addFromBytes(owner, TestMediaOwner.Collections.AVATAR, PNG, "image/png", "b.png");

        assertThat(mediaService.all(owner, TestMediaOwner.Collections.AVATAR))
                .extracting(Media::getId)
                .containsExactly(second.getId());
        assertThat(storage.head(first.getStorageKey())).isEmpty();
        assertThat(storage.head(second.getStorageKey())).isPresent();

        // Multi-file collections keep everything, in order.
        mediaService.addFromBytes(owner, TestMediaOwner.Collections.DOCS, "1".getBytes(), "text/plain", "1.txt");
        mediaService.addFromBytes(owner, TestMediaOwner.Collections.DOCS, "2".getBytes(), "text/plain", "2.txt");
        assertThat(mediaService.all(owner, TestMediaOwner.Collections.DOCS))
                .extracting(Media::getFileName)
                .containsExactly("1.txt", "2.txt");
    }

    @Test
    void rolledBackDeletionKeepsTheFile() {
        TestMediaOwner.Owner owner = new TestMediaOwner.Owner(UUID.randomUUID());
        Media kept = mediaService.addFromBytes(owner, TestMediaOwner.Collections.AVATAR, PNG, "image/png", "k.png");

        tx.executeWithoutResult(status -> {
            mediaService.clear(owner, TestMediaOwner.Collections.AVATAR);
            status.setRollbackOnly();
        });

        assertThat(mediaService.first(owner, TestMediaOwner.Collections.AVATAR)).isPresent();
        assertThat(storage.head(kept.getStorageKey())).isPresent();
    }

    @Test
    void rolledBackAddRemovesTheUploadedObject() {
        TestMediaOwner.Owner owner = new TestMediaOwner.Owner(UUID.randomUUID());
        String[] key = new String[1];

        tx.executeWithoutResult(status -> {
            key[0] = mediaService
                    .addFromBytes(
                            owner,
                            TestMediaOwner.Collections.DOCS,
                            "x".getBytes(StandardCharsets.UTF_8),
                            "text/plain",
                            "x.txt")
                    .getStorageKey();
            status.setRollbackOnly();
        });

        assertThat(storage.head(key[0])).isEmpty();
        assertThat(mediaService.all(owner, TestMediaOwner.Collections.DOCS)).isEmpty();
    }

    @Test
    void purgesStalePendingUploads() throws Exception {
        TestSession s = register("purge@example.com");
        JsonNode pending = prepare(s, "avatar", "image/png", PNG.length, 200);
        putTo(pending, PNG, "image/png");
        UUID id = UUID.fromString(pending.get("mediaId").asString());
        String key = mediaService.get(id).getStorageKey();
        jdbc.update("update media set created_at = now() - interval '25 hours' where id = ?", id);

        assertThat(mediaService.purgePending()).isEqualTo(1);

        assertThat(jdbc.queryForObject("select count(*) from media", Integer.class))
                .isZero();
        assertThat(storage.head(key)).isEmpty();
    }

    @Test
    void sanitizesFileNames() {
        assertThat(MediaService.sanitize("../../etc/passwd")).isEqualTo("passwd");
        assertThat(MediaService.sanitize("Photo d'été (1).JPG")).isEqualTo("Photo-d-t-1-.JPG");
        assertThat(MediaService.sanitize(null)).isEqualTo("file");
    }
}
