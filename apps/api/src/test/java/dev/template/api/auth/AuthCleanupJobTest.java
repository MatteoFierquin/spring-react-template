package dev.template.api.auth;

import static org.assertj.core.api.Assertions.assertThat;

import dev.template.api.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

class AuthCleanupJobTest extends IntegrationTest {

    @Autowired
    private AuthCleanupJob job;

    @Test
    void purgesExpiredTokensAndDeadSessions() throws Exception {
        TestSession alive = register("alive@example.com");
        TestSession dead = login("alive@example.com", PASSWORD);
        jdbc.update(
                "update auth_sessions set revoked_at = now() - interval '30 days', revoked_reason = 'LOGOUT' where id = ?",
                dead.sessionId());
        jdbc.update(
                "update auth_tokens set expires_at = now() - interval '1 day' where session_id = ? and type = 'ACCESS'",
                alive.sessionId());

        job.purge();

        assertThat(jdbc.queryForObject("select count(*) from auth_sessions", Integer.class))
                .isEqualTo(1);
        assertThat(jdbc.queryForObject(
                        "select count(*) from auth_tokens where session_id = ?", Integer.class, alive.sessionId()))
                .isEqualTo(1);
    }
}
