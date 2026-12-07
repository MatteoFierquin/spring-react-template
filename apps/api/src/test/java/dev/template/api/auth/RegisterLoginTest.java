package dev.template.api.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.template.api.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import tools.jackson.databind.JsonNode;

class RegisterLoginTest extends IntegrationTest {

    @Test
    void registerSignsInAndSendsVerificationEmail() throws Exception {
        TestSession session = register("Alice@Example.com");

        assertThat(session.email()).isEqualTo("alice@example.com");
        assertThat(session.accessToken()).startsWith("at_");
        assertThat(session.refreshToken()).startsWith("rt_");
        assertThat(mailbox.last("alice@example.com").getSubject()).isEqualTo("Confirmez votre adresse email");

        mvc.perform(get("/api/v1/auth/me").with(bearer(session)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("alice@example.com"))
                .andExpect(jsonPath("$.emailVerified").value(false))
                .andExpect(jsonPath("$.roles[0]").value("USER"));
    }

    @Test
    void registerRejectsTakenEmailAndInvalidFields() throws Exception {
        register("bob@example.com");

        JsonNode taken = postJson(
                "/api/v1/auth/register",
                Map.of("name", "Bob", "email", "BOB@example.com", "password", PASSWORD, "platform", "IOS"),
                400);
        assertThat(taken.get("code").asString()).isEqualTo("validation.failed");
        assertThat(taken.get("errors").get("email").get(0).asString()).isEqualTo("taken");

        JsonNode invalid = postJson(
                "/api/v1/auth/register",
                Map.of("name", "", "email", "nope", "password", "short", "platform", "IOS"),
                400);
        assertThat(invalid.get("errors").get("name").get(0).asString()).isEqualTo("not_blank");
        assertThat(invalid.get("errors").get("email").get(0).asString()).isEqualTo("email");
        assertThat(invalid.get("errors").get("password").get(0).asString()).isEqualTo("size");
    }

    @Test
    void platformIsRequiredUnlessWebHeader() throws Exception {
        JsonNode missing = postJson(
                "/api/v1/auth/register",
                Map.of("name", "Carl", "email", "carl@example.com", "password", PASSWORD),
                400);
        assertThat(missing.get("errors").get("platform").get(0).asString()).isEqualTo("not_null");
    }

    @Test
    void loginWithWrongPasswordOrUnknownEmail() throws Exception {
        register("dora@example.com");

        JsonNode wrong = postJson(
                "/api/v1/auth/login",
                Map.of("email", "dora@example.com", "password", "nope-nope", "platform", "IOS"),
                401);
        assertThat(wrong.get("code").asString()).isEqualTo("auth.invalid_credentials");

        JsonNode unknown = postJson(
                "/api/v1/auth/login",
                Map.of("email", "ghost@example.com", "password", PASSWORD, "platform", "IOS"),
                401);
        assertThat(unknown.get("code").asString()).isEqualTo("auth.invalid_credentials");
    }

    @Test
    void loginReturnsTokensAndUser() throws Exception {
        register("eve@example.com");
        JsonNode body = postJson(
                "/api/v1/auth/login",
                Map.of("email", "EVE@example.com", "password", PASSWORD, "platform", "IOS", "deviceName", "iPhone"),
                200);
        assertThat(body.get("twoFactorRequired").asBoolean()).isFalse();
        assertThat(body.get("auth").get("user").get("email").asString()).isEqualTo("eve@example.com");
        assertThat(body.get("auth").get("tokens").get("refreshToken").asString())
                .startsWith("rt_");
    }

    @Test
    void webLoginPutsRefreshTokenInHttpOnlyCookie() throws Exception {
        register("web@example.com");
        var result = mvc.perform(post("/api/v1/auth/login")
                        .header("X-Client", "web")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"web@example.com\",\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.auth.tokens.refreshToken").doesNotExist())
                .andReturn();
        String cookie = result.getResponse().getHeader("Set-Cookie");
        assertThat(cookie)
                .startsWith("refresh_token=rt_")
                .contains("HttpOnly", "Secure", "SameSite=Strict", "Path=/api/v1/auth");
    }

    @Test
    void meRequiresValidToken() throws Exception {
        mvc.perform(get("/api/v1/auth/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/auth/me").with(bearer("at_garbage")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("auth.token_invalid"));
    }
}
