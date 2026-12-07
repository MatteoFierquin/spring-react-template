package dev.template.api.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.template.api.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class MeTest extends IntegrationTest {

    @Test
    void updatesProfile() throws Exception {
        TestSession session = register("me@example.com");

        mvc.perform(patch("/api/v1/me")
                        .with(bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"New Name\",\"locale\":\"en\",\"timezone\":\"Europe/Paris\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("New Name"))
                .andExpect(jsonPath("$.locale").value("en"))
                .andExpect(jsonPath("$.timezone").value("Europe/Paris"));

        mvc.perform(patch("/api/v1/me")
                        .with(bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"timezone\":\"Mars/Olympus\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.timezone[0]").value("invalid"));
    }

    @Test
    void deletesAccountWithPassword() throws Exception {
        TestSession session = register("bye@example.com");

        mvc.perform(delete("/api/v1/me")
                        .with(bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"wrong-password\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.password[0]").value("invalid"));
        mvc.perform(delete("/api/v1/me")
                        .with(bearer(session))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isNoContent());

        assertThat(jdbc.queryForObject("select count(*) from users", Integer.class))
                .isZero();
        assertThat(jdbc.queryForObject("select count(*) from auth_sessions", Integer.class))
                .isZero();
        mvc.perform(patch("/api/v1/me").with(bearer(session))).andExpect(status().isUnauthorized());
    }
}
