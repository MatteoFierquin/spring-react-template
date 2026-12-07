package dev.template.api.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.template.api.support.IntegrationTest;
import org.junit.jupiter.api.Test;

class SessionsTest extends IntegrationTest {

    @Test
    void listsDevicesAndFlagsTheCurrentOne() throws Exception {
        TestSession phone = register("devices@example.com");
        login("devices@example.com", PASSWORD);

        mvc.perform(get("/api/v1/auth/sessions").with(bearer(phone)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[?(@.current == true)].id")
                        .value(phone.sessionId().toString()));
    }

    @Test
    void revokingADeviceKillsItsAccessTokenImmediately() throws Exception {
        TestSession phone = register("revoke@example.com");
        TestSession laptop = login("revoke@example.com", PASSWORD);
        mvc.perform(get("/api/v1/auth/me").with(bearer(laptop))).andExpect(status().isOk());

        mvc.perform(delete("/api/v1/auth/sessions/" + laptop.sessionId()).with(bearer(phone)))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/auth/me").with(bearer(laptop))).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/auth/me").with(bearer(phone))).andExpect(status().isOk());
    }

    @Test
    void cannotRevokeSomeoneElsesSession() throws Exception {
        TestSession mine = register("mine@example.com");
        TestSession theirs = register("theirs@example.com");

        mvc.perform(delete("/api/v1/auth/sessions/" + theirs.sessionId()).with(bearer(mine)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("auth.session_not_found"));
    }

    @Test
    void signOutEverywhereElse() throws Exception {
        TestSession current = register("everywhere@example.com");
        TestSession other1 = login("everywhere@example.com", PASSWORD);
        TestSession other2 = login("everywhere@example.com", PASSWORD);

        mvc.perform(delete("/api/v1/auth/sessions").with(bearer(current))).andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/auth/me").with(bearer(current))).andExpect(status().isOk());
        mvc.perform(get("/api/v1/auth/me").with(bearer(other1))).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/v1/auth/me").with(bearer(other2))).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutRevokesTheCurrentSession() throws Exception {
        TestSession session = register("logout@example.com");

        mvc.perform(post("/api/v1/auth/logout").with(bearer(session))).andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/auth/me").with(bearer(session))).andExpect(status().isUnauthorized());
        postJson("/api/v1/auth/refresh", java.util.Map.of("refreshToken", session.refreshToken()), 401);
    }
}
