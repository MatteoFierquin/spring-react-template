package dev.template.api.support;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.template.api.common.security.RateLimiter;
import dev.template.api.user.Role;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Base class for integration tests: full context, real Postgres and S3 (Testcontainers), in-process
 * SMTP, MockMvc. Tables, mailbox and rate limits are reset before each test.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import({TestcontainersConfiguration.class, TestMailConfiguration.class, DatabaseCleaner.class})
public abstract class IntegrationTest {

    public static final String PASSWORD = "correct-horse-battery";

    @Autowired
    protected MockMvc mvc;

    @Autowired
    protected JsonMapper json;

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    protected Mailbox mailbox;

    @Autowired
    private DatabaseCleaner databaseCleaner;

    @Autowired
    private RateLimiter rateLimiter;

    @BeforeEach
    void resetState() {
        databaseCleaner.clean();
        mailbox.clear();
        rateLimiter.reset();
    }

    /** A signed-in mobile session. */
    public record TestSession(UUID userId, String email, UUID sessionId, String accessToken, String refreshToken) {}

    protected TestSession register(String email) throws Exception {
        JsonNode body = postJson(
                "/api/v1/auth/register",
                Map.of("name", "Test User", "email", email, "password", PASSWORD, "platform", "ANDROID"),
                201);
        return session(body);
    }

    protected TestSession registerAdmin(String email) throws Exception {
        TestSession session = register(email);
        jdbc.update("insert into user_roles (user_id, role) values (?, ?)", session.userId(), Role.ADMIN.name());
        return login(email, PASSWORD);
    }

    protected TestSession login(String email, String password) throws Exception {
        JsonNode body = postJson(
                "/api/v1/auth/login", Map.of("email", email, "password", password, "platform", "ANDROID"), 200);
        return session(body.get("auth"));
    }

    protected JsonNode postJson(String path, Object body, int expectedStatus) throws Exception {
        return postJson(path, body, expectedStatus, null);
    }

    protected JsonNode postJson(String path, Object body, int expectedStatus, String accessToken) throws Exception {
        var request = post(path).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(body));
        if (accessToken != null) request.with(bearer(accessToken));
        String content = mvc.perform(request)
                .andExpect(status().is(expectedStatus))
                .andReturn()
                .getResponse()
                .getContentAsString();
        return content.isEmpty() ? json.nullNode() : json.readTree(content);
    }

    protected static RequestPostProcessor bearer(String accessToken) {
        return request -> {
            request.addHeader(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken);
            return request;
        };
    }

    protected static RequestPostProcessor bearer(TestSession session) {
        return bearer(session.accessToken());
    }

    protected static RequestPostProcessor fromIp(String ip) {
        return request -> {
            request.setRemoteAddr(ip);
            return request;
        };
    }

    private static TestSession session(JsonNode auth) {
        JsonNode user = auth.get("user");
        JsonNode tokens = auth.get("tokens");
        return new TestSession(
                UUID.fromString(user.get("id").asString()),
                user.get("email").asString(),
                UUID.fromString(tokens.get("sessionId").asString()),
                tokens.get("accessToken").asString(),
                tokens.hasNonNull("refreshToken") ? tokens.get("refreshToken").asString() : null);
    }
}
