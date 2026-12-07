package dev.template.api.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.template.api.support.IntegrationTest;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import tools.jackson.databind.JsonNode;

class TwoFactorTest extends IntegrationTest {

    @org.springframework.beans.factory.annotation.Autowired
    private dev.template.api.common.security.RateLimiter rateLimiter;

    private Map<String, String> credentials(String email) {
        return Map.of("email", email, "password", PASSWORD, "platform", "IOS");
    }

    @Test
    void fullTwoFactorLifecycle() throws Exception {
        TestSession session = register("totp@example.com");

        // Enable: pending secret + otpauth URI.
        JsonNode setup = postJson("/api/v1/auth/two-factor/enable", Map.of(), 200, session.accessToken());
        String secret = setup.get("secret").asString();
        assertThat(setup.get("otpauthUri").asString())
                .startsWith("otpauth://totp/")
                .contains("secret=" + secret);

        // Wrong code, then the right one: 8 recovery codes.
        postJson("/api/v1/auth/two-factor/confirm", Map.of("code", "000000"), 400, session.accessToken());
        JsonNode confirmed = postJson(
                "/api/v1/auth/two-factor/confirm",
                Map.of("code", Totp.code(secret, Instant.now())),
                200,
                session.accessToken());
        assertThat(confirmed.get("recoveryCodes")).hasSize(8);
        String recoveryCode = confirmed.get("recoveryCodes").get(0).asString();
        mvc.perform(get("/api/v1/auth/me").with(bearer(session)))
                .andExpect(jsonPath("$.twoFactorEnabled").value(true));

        // Login now needs a second step.
        JsonNode login = postJson("/api/v1/auth/login", credentials("totp@example.com"), 200);
        assertThat(login.get("twoFactorRequired").asBoolean()).isTrue();
        assertThat(login.get("auth").isNull()).isTrue();
        String challenge = login.get("challengeToken").asString();

        // The code used at confirmation cannot be replayed; the next time step works.
        postJson(
                "/api/v1/auth/login/two-factor",
                Map.of("challengeToken", challenge, "code", Totp.code(secret, Instant.now())),
                401);
        JsonNode auth = postJson(
                "/api/v1/auth/login/two-factor",
                Map.of(
                        "challengeToken",
                        challenge,
                        "code",
                        Totp.code(secret, Instant.now().plusSeconds(30))),
                200);
        assertThat(auth.get("tokens").get("accessToken").asString()).startsWith("at_");

        // A challenge is single use.
        postJson(
                "/api/v1/auth/login/two-factor",
                Map.of("challengeToken", challenge, "recoveryCode", recoveryCode),
                401);

        // Recovery code: works once.
        String challenge2 = postJson("/api/v1/auth/login", credentials("totp@example.com"), 200)
                .get("challengeToken")
                .asString();
        postJson(
                "/api/v1/auth/login/two-factor",
                Map.of("challengeToken", challenge2, "recoveryCode", recoveryCode.toUpperCase()),
                200);
        String challenge3 = postJson("/api/v1/auth/login", credentials("totp@example.com"), 200)
                .get("challengeToken")
                .asString();
        JsonNode reused = postJson(
                "/api/v1/auth/login/two-factor",
                Map.of("challengeToken", challenge3, "recoveryCode", recoveryCode),
                401);
        assertThat(reused.get("code").asString()).isEqualTo("auth.two_factor_code_invalid");

        // Disable needs the password.
        mvc.perform(delete("/api/v1/auth/two-factor")
                        .with(bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"wrong-password\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("auth.invalid_password"));
        mvc.perform(delete("/api/v1/auth/two-factor")
                        .with(bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isNoContent());
        assertThat(postJson("/api/v1/auth/login", credentials("totp@example.com"), 200)
                        .get("twoFactorRequired")
                        .asBoolean())
                .isFalse();
    }

    @Test
    void challengeIsBurnedAfterTooManyWrongCodes() throws Exception {
        TestSession session = register("burn@example.com");
        String secret = postJson("/api/v1/auth/two-factor/enable", Map.of(), 200, session.accessToken())
                .get("secret")
                .asString();
        postJson(
                "/api/v1/auth/two-factor/confirm",
                Map.of("code", Totp.code(secret, Instant.now())),
                200,
                session.accessToken());
        String challenge = postJson("/api/v1/auth/login", credentials("burn@example.com"), 200)
                .get("challengeToken")
                .asString();

        for (int i = 0; i < TwoFactorChallenge.MAX_ATTEMPTS; i++) {
            postJson("/api/v1/auth/login/two-factor", Map.of("challengeToken", challenge, "code", "000000"), 401);
        }
        rateLimiter.reset(); // isolate the attempt cap from the rate limiter
        JsonNode burned = postJson(
                "/api/v1/auth/login/two-factor",
                Map.of(
                        "challengeToken",
                        challenge,
                        "code",
                        Totp.code(secret, Instant.now().plusSeconds(30))),
                401);
        assertThat(burned.get("code").asString()).isEqualTo("auth.challenge_invalid");
    }
}
