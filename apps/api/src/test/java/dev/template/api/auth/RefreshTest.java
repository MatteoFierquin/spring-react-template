package dev.template.api.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.template.api.support.IntegrationTest;
import jakarta.servlet.http.Cookie;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import tools.jackson.databind.JsonNode;

class RefreshTest extends IntegrationTest {

    private JsonNode refresh(String refreshToken, int expectedStatus) throws Exception {
        return postJson("/api/v1/auth/refresh", Map.of("refreshToken", refreshToken), expectedStatus);
    }

    @Test
    void refreshRotatesAndSlides() throws Exception {
        TestSession session = register("slide@example.com");
        Instant firstExpiry = jdbc.queryForObject(
                        "select expires_at from auth_tokens where session_id = ? and type = 'REFRESH'",
                        java.sql.Timestamp.class,
                        session.sessionId())
                .toInstant();
        Thread.sleep(20);

        JsonNode tokens = refresh(session.refreshToken(), 200);

        String newRefresh = tokens.get("refreshToken").asString();
        assertThat(newRefresh).isNotEqualTo(session.refreshToken());
        assertThat(tokens.get("sessionId").asString())
                .isEqualTo(session.sessionId().toString());
        assertThat(Instant.parse(tokens.get("refreshTokenExpiresAt").asString()))
                .isAfter(firstExpiry);
        mvc.perform(get("/api/v1/auth/me").with(bearer(tokens.get("accessToken").asString())))
                .andExpect(status().isOk());
    }

    @Test
    void oldAccessTokenIsRefusedImmediatelyAfterRefresh() throws Exception {
        TestSession session = register("revoked-access@example.com");
        // Warm the access token cache first: revocation must evict it.
        mvc.perform(get("/api/v1/auth/me").with(bearer(session))).andExpect(status().isOk());

        refresh(session.refreshToken(), 200);

        mvc.perform(get("/api/v1/auth/me").with(bearer(session))).andExpect(status().isUnauthorized());
    }

    @Test
    void reusingARefreshTokenAfterGraceRevokesTheSession() throws Exception {
        TestSession session = register("reuse@example.com");
        JsonNode rotated = refresh(session.refreshToken(), 200);
        jdbc.update(
                "update auth_tokens set used_at = now() - interval '1 minute' where session_id = ? and used_at is not null",
                session.sessionId());

        JsonNode reused = refresh(session.refreshToken(), 401);

        assertThat(reused.get("code").asString()).isEqualTo("auth.refresh_reused");
        assertThat(jdbc.queryForObject(
                        "select revoked_reason from auth_sessions where id = ?", String.class, session.sessionId()))
                .isEqualTo("REUSE_DETECTED");
        // The legitimate holder of the newest pair is signed out too.
        refresh(rotated.get("refreshToken").asString(), 401);
        mvc.perform(get("/api/v1/auth/me")
                        .with(bearer(rotated.get("accessToken").asString())))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void reuseWithinGraceReturnsTheSamePair() throws Exception {
        TestSession session = register("grace@example.com");

        JsonNode first = refresh(session.refreshToken(), 200);
        JsonNode second = refresh(session.refreshToken(), 200);

        assertThat(second.get("accessToken").asString())
                .isEqualTo(first.get("accessToken").asString());
        assertThat(second.get("refreshToken").asString())
                .isEqualTo(first.get("refreshToken").asString());
        assertThat(jdbc.queryForObject(
                        "select revoked_at is null from auth_sessions where id = ?",
                        Boolean.class,
                        session.sessionId()))
                .isTrue();
        mvc.perform(get("/api/v1/auth/me").with(bearer(second.get("accessToken").asString())))
                .andExpect(status().isOk());
    }

    @Test
    void concurrentRefreshesGetTheSamePair() throws Exception {
        TestSession session = register("concurrent@example.com");
        try (var executor = Executors.newFixedThreadPool(4)) {
            List<CompletableFuture<JsonNode>> calls = java.util.stream.IntStream.range(0, 4)
                    .mapToObj(i -> CompletableFuture.supplyAsync(
                            () -> {
                                try {
                                    return refresh(session.refreshToken(), 200);
                                } catch (Exception e) {
                                    throw new RuntimeException(e);
                                }
                            },
                            executor))
                    .toList();
            List<String> refreshTokens = calls.stream()
                    .map(CompletableFuture::join)
                    .map(n -> n.get("refreshToken").asString())
                    .distinct()
                    .toList();
            assertThat(refreshTokens).hasSize(1);
        }
    }

    @Test
    void sessionPastAbsoluteLifetimeIsRefused() throws Exception {
        TestSession session = register("absolute@example.com");
        jdbc.update(
                "update auth_sessions set absolute_expires_at = now() - interval '1 second' where id = ?",
                session.sessionId());

        JsonNode body = refresh(session.refreshToken(), 401);

        assertThat(body.get("code").asString()).isEqualTo("auth.session_expired");
    }

    @Test
    void expiredOrUnknownRefreshTokenIsRefused() throws Exception {
        TestSession session = register("expired@example.com");
        jdbc.update(
                "update auth_tokens set expires_at = now() - interval '1 second' where session_id = ? and type = 'REFRESH'",
                session.sessionId());

        assertThat(refresh(session.refreshToken(), 401).get("code").asString()).isEqualTo("auth.refresh_invalid");
        assertThat(refresh("rt_unknown", 401).get("code").asString()).isEqualTo("auth.refresh_invalid");
    }

    @Test
    void webRefreshReadsAndRotatesTheCookie() throws Exception {
        register("webrefresh@example.com");
        String setCookie = mvc.perform(post("/api/v1/auth/login")
                        .header("X-Client", "web")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"webrefresh@example.com\",\"password\":\"" + PASSWORD + "\"}"))
                .andReturn()
                .getResponse()
                .getHeader("Set-Cookie");
        String refreshToken = setCookie.substring("refresh_token=".length(), setCookie.indexOf(';'));

        String rotated = mvc.perform(post("/api/v1/auth/refresh").cookie(new Cookie("refresh_token", refreshToken)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").exists())
                .andExpect(jsonPath("$.refreshToken").doesNotExist())
                .andReturn()
                .getResponse()
                .getHeader("Set-Cookie");

        assertThat(rotated).startsWith("refresh_token=rt_").doesNotContain(refreshToken);
    }
}
