package dev.template.api.user;

import static org.assertj.core.api.Assertions.assertThat;

import dev.template.api.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** The command's System.exit is not exercised here: only the service it calls. */
class CreateAdminCommandTest extends IntegrationTest {

    @Autowired
    private UserService users;

    @Test
    void createsOrPromotes() throws Exception {
        assertThat(users.grantAdmin("New.Admin@example.com", "Admin", "some-password-123"))
                .isTrue();
        login("new.admin@example.com", "some-password-123");

        register("existing@example.com");
        assertThat(users.grantAdmin("existing@example.com", "ignored", "ignored"))
                .isFalse();
        assertThat(jdbc.queryForObject("select count(*) from user_roles where role = 'ADMIN'", Integer.class))
                .isEqualTo(2);
    }
}
