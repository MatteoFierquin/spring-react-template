package dev.template.api.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.template.api.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;

class EmailVerificationTest extends IntegrationTest {

    @Test
    void verifyWithEmailedToken() throws Exception {
        TestSession session = register("verify@example.com");
        String token = mailbox.lastToken("verify@example.com");

        postJson("/api/v1/auth/email/verify", Map.of("token", token), 204);

        mvc.perform(get("/api/v1/auth/me").with(bearer(session)))
                .andExpect(jsonPath("$.emailVerified").value(true));
        assertThat(mailbox.last("verify@example.com").getSubject()).startsWith("Bienvenue");
        postJson("/api/v1/auth/email/verify", Map.of("token", token), 400);
    }

    @Test
    void invalidTokenIsRejected() throws Exception {
        var body = postJson("/api/v1/auth/email/verify", Map.of("token", "ev_nope"), 400);
        assertThat(body.get("code").asString()).isEqualTo("auth.verification_token_invalid");
    }

    @Test
    void resendSendsANewEmailUntilVerified() throws Exception {
        TestSession session = register("resend@example.com");

        postJson("/api/v1/auth/email/verification-notification", Map.of(), 202, session.accessToken());
        assertThat(mailbox.to("resend@example.com")).hasSize(2);

        postJson("/api/v1/auth/email/verify", Map.of("token", mailbox.lastToken("resend@example.com")), 204);
        var body = postJson("/api/v1/auth/email/verification-notification", Map.of(), 409, session.accessToken());
        assertThat(body.get("code").asString()).isEqualTo("auth.email_already_verified");
        mvc.perform(get("/api/v1/auth/me").with(bearer(session))).andExpect(status().isOk());
    }

    @Test
    void emailIsLocalized() throws Exception {
        postJson(
                "/api/v1/auth/register",
                Map.of(
                        "name", "Ann",
                        "email", "en@example.com",
                        "password", PASSWORD,
                        "platform", "IOS",
                        "locale", "en"),
                201);
        assertThat(mailbox.last("en@example.com").getSubject()).isEqualTo("Confirm your email address");
    }
}
