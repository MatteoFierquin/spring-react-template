package dev.template.api.user;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.template.api.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class AdminUsersTest extends IntegrationTest {

    @Test
    void regularUserGetsProblemDetail403() throws Exception {
        TestSession user = register("user@example.com");

        mvc.perform(get("/api/v1/admin/users").with(bearer(user)))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.code").value("auth.forbidden"));
        mvc.perform(get("/api/v1/admin/audit").with(bearer(user))).andExpect(status().isForbidden());
    }

    @Test
    void adminListsAndFiltersUsers() throws Exception {
        TestSession admin = registerAdmin("admin@example.com");
        register("zoe@example.com");
        register("yann@example.com");

        mvc.perform(get("/api/v1/admin/users").with(bearer(admin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(3))
                .andExpect(jsonPath("$.page.totalElements").value(3))
                .andExpect(jsonPath("$.page.number").value(0));
        mvc.perform(get("/api/v1/admin/users?q=ZOE").with(bearer(admin)))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].email").value("zoe@example.com"));
        mvc.perform(get("/api/v1/admin/users?role=ADMIN").with(bearer(admin)))
                .andExpect(jsonPath("$.items.length()").value(1));
        mvc.perform(get("/api/v1/admin/users?sort=email&size=2").with(bearer(admin)))
                .andExpect(jsonPath("$.items[0].email").value("admin@example.com"))
                .andExpect(jsonPath("$.page.totalPages").value(2));
        mvc.perform(get("/api/v1/admin/users?sort=passwordHash").with(bearer(admin)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.sort[0]").value("not_allowed"));
    }

    @Test
    void promotingAUserTakesEffectImmediately() throws Exception {
        TestSession admin = registerAdmin("boss@example.com");
        TestSession user = register("promoted@example.com");
        mvc.perform(get("/api/v1/admin/users").with(bearer(user))).andExpect(status().isForbidden());

        mvc.perform(put("/api/v1/admin/users/" + user.userId() + "/roles")
                        .with(bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roles\":[\"USER\",\"ADMIN\"]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.permissions").isArray());

        // Same access token: cached authorities were evicted.
        mvc.perform(get("/api/v1/admin/users").with(bearer(user))).andExpect(status().isOk());
    }

    @Test
    void lastAdminCannotBeDemotedOrDeleted() throws Exception {
        TestSession admin = registerAdmin("only@example.com");

        mvc.perform(put("/api/v1/admin/users/" + admin.userId() + "/roles")
                        .with(bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roles\":[\"USER\"]}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("user.last_admin"));
        mvc.perform(delete("/api/v1/admin/users/" + admin.userId()).with(bearer(admin)))
                .andExpect(status().isConflict());
        mvc.perform(delete("/api/v1/me")
                        .with(bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"" + PASSWORD + "\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("user.last_admin"));

        // With a second admin, demotion is fine.
        TestSession second = registerAdmin("second@example.com");
        mvc.perform(put("/api/v1/admin/users/" + admin.userId() + "/roles")
                        .with(bearer(second))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roles\":[\"USER\"]}"))
                .andExpect(status().isOk());
    }

    @Test
    void adminRevokesAllSessionsOfAUser() throws Exception {
        TestSession admin = registerAdmin("revoker@example.com");
        TestSession user = register("victim@example.com");

        mvc.perform(get("/api/v1/admin/users/" + user.userId() + "/sessions").with(bearer(admin)))
                .andExpect(jsonPath("$.length()").value(1));
        mvc.perform(delete("/api/v1/admin/users/" + user.userId() + "/sessions").with(bearer(admin)))
                .andExpect(status().isNoContent());

        mvc.perform(get("/api/v1/auth/me").with(bearer(user))).andExpect(status().isUnauthorized());
    }

    @Test
    void roleChangesAreAudited() throws Exception {
        TestSession admin = registerAdmin("auditor@example.com");
        TestSession user = register("audited@example.com");
        mvc.perform(put("/api/v1/admin/users/" + user.userId() + "/roles")
                        .with(bearer(admin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"roles\":[\"USER\",\"ADMIN\"]}"))
                .andExpect(status().isOk());

        String body = mvc.perform(get("/api/v1/admin/audit?entityType=User&entityId=" + user.userId())
                        .with(bearer(admin)))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();
        var entries = json.readTree(body);
        assertThat(entries.size()).isGreaterThanOrEqualTo(2);
        var latest = entries.get(0);
        assertThat(latest.get("type").asString()).isEqualTo("UPDATE");
        assertThat(latest.get("author").asString()).isEqualTo("auditor@example.com");
        assertThat(latest.get("changedProperties").toString()).contains("roles");
        assertThat(latest.get("state").toString()).doesNotContain("passwordHash");
    }
}
