package dev.template.api.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.template.api.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;

class PasswordResetTest extends IntegrationTest {

    @Test
    void unknownEmailIsAcceptedSilently() throws Exception {
        postJson("/api/v1/auth/password/forgot", Map.of("email", "nobody@example.com"), 202);
        assertThat(mailbox.to("nobody@example.com")).isEmpty();
    }

    @Test
    void resetChangesPasswordAndRevokesEverySession() throws Exception {
        TestSession phone = register("reset@example.com");
        TestSession laptop = login("reset@example.com", PASSWORD);

        postJson("/api/v1/auth/password/forgot", Map.of("email", "reset@example.com"), 202);
        assertThat(mailbox.last("reset@example.com").getSubject()).contains("mot de passe");
        String token = mailbox.lastToken("reset@example.com");
        assertThat(mailbox.body(mailbox.last("reset@example.com")))
                .contains("http://localhost:5173/reset-password?token=");

        postJson("/api/v1/auth/password/reset", Map.of("token", token, "password", "brand-new-password"), 204);

        mvc.perform(get("/api/v1/auth/me").with(bearer(phone))).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/auth/me").with(bearer(laptop))).andExpect(status().isUnauthorized());
        postJson("/api/v1/auth/refresh", Map.of("refreshToken", phone.refreshToken()), 401);
        postJson(
                "/api/v1/auth/login",
                Map.of("email", "reset@example.com", "password", PASSWORD, "platform", "IOS"),
                401);
        login("reset@example.com", "brand-new-password");

        // Single use.
        var reused = postJson("/api/v1/auth/password/reset", Map.of("token", token, "password", "another-one-1"), 400);
        assertThat(reused.get("code").asString()).isEqualTo("auth.reset_token_invalid");
    }

    @Test
    void expiredTokenIsRejected() throws Exception {
        register("late@example.com");
        postJson("/api/v1/auth/password/forgot", Map.of("email", "late@example.com"), 202);
        String token = mailbox.lastToken("late@example.com");
        jdbc.update("update password_reset_tokens set expires_at = now() - interval '1 second'");

        postJson("/api/v1/auth/password/reset", Map.of("token", token, "password", "brand-new-password"), 400);
    }
}
