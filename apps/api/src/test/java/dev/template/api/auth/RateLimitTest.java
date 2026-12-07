package dev.template.api.auth;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.template.api.support.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class RateLimitTest extends IntegrationTest {

    private static final String WRONG_LOGIN =
            "{\"email\":\"target@example.com\",\"password\":\"wrong-password\",\"platform\":\"IOS\"}";

    @Test
    void loginIsLimitedPerEmail() throws Exception {
        for (int i = 0; i < 5; i++) {
            mvc.perform(post("/api/v1/auth/login")
                            .with(fromIp("10.0.0." + i))
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(WRONG_LOGIN))
                    .andExpect(status().isUnauthorized());
        }
        mvc.perform(post("/api/v1/auth/login")
                        .with(fromIp("10.0.0.99"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(WRONG_LOGIN))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.code").value("auth.too_many_attempts"))
                .andExpect(jsonPath("$.status").value(429));
    }

    @Test
    void forgotPasswordIsLimitedPerEmail() throws Exception {
        String body = "{\"email\":\"spam@example.com\"}";
        for (int i = 0; i < 3; i++) {
            mvc.perform(post("/api/v1/auth/password/forgot")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isAccepted());
        }
        mvc.perform(post("/api/v1/auth/password/forgot")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isTooManyRequests());
    }
}
