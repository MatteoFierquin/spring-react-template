package dev.template.api.common.push;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import dev.template.api.common.config.PushProperties;
import dev.template.api.support.IntegrationTest;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

class PushTest extends IntegrationTest {

    @Autowired
    private PushTokenRepository tokens;

    private void registerToken(TestSession s, String token) throws Exception {
        mvc.perform(put("/api/v1/me/push-tokens")
                        .with(bearer(s))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"" + token + "\",\"platform\":\"ANDROID\"}"))
                .andExpect(status().isNoContent());
    }

    @Test
    void registersMovesAndUnregistersTokens() throws Exception {
        TestSession alice = register("push-alice@example.com");
        TestSession bob = register("push-bob@example.com");

        registerToken(alice, "ExponentPushToken[device-1]");
        registerToken(alice, "ExponentPushToken[device-1]");
        assertThat(tokens.findByUserId(alice.userId())).hasSize(1);

        // Same phone, other account: the token follows the last user.
        registerToken(bob, "ExponentPushToken[device-1]");
        assertThat(tokens.findByUserId(alice.userId())).isEmpty();
        assertThat(tokens.findByUserId(bob.userId())).hasSize(1);

        mvc.perform(delete("/api/v1/me/push-tokens")
                        .with(bearer(bob))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"token\":\"ExponentPushToken[device-1]\"}"))
                .andExpect(status().isNoContent());
        assertThat(tokens.count()).isZero();
    }

    @Test
    void deliversAndForgetsUnregisteredDevices() throws Exception {
        TestSession s = register("push@example.com");
        registerToken(s, "ExponentPushToken[alive]");
        registerToken(s, "ExponentPushToken[gone]");

        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer expo = MockRestServiceServer.bindTo(builder).build();
        expo.expect(requestTo("https://exp.host/--/api/v2/push/send"))
                .andExpect(method(HttpMethod.POST))
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].title").value("Hello"))
                .andExpect(jsonPath("$[0].data.noteId").value("42"))
                .andRespond(withSuccess("""
                        {"data":[
                          {"status":"ok","id":"t1"},
                          {"status":"error","message":"not registered","details":{"error":"DeviceNotRegistered"}}
                        ]}""", MediaType.APPLICATION_JSON));
        PushDeliveryJob job = new PushDeliveryJob(
                tokens, new ExpoPushClient(builder, new PushProperties(true, "https://exp.host", null)));

        job.deliver(s.userId(), "Hello", "World", Map.of("noteId", "42"));

        expo.verify();
        assertThat(tokens.findByUserId(s.userId()))
                .extracting(PushToken::getToken)
                .containsExactly("ExponentPushToken[alive]");
    }
}
