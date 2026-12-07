package dev.template.api.common.push;

import com.fasterxml.jackson.annotation.JsonInclude;
import dev.template.api.common.config.PushProperties;
import java.util.List;
import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** HTTP client for the Expo Push Service ({@code POST /--/api/v2/push/send}, 100 messages max per call). */
@Component
public class ExpoPushClient {

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Message(String to, String title, String body, Map<String, String> data, String sound) {}

    public record Ticket(String status, String id, String message, Details details) {
        public boolean deviceNotRegistered() {
            return "error".equals(status) && details != null && "DeviceNotRegistered".equals(details.error());
        }
    }

    public record Details(String error) {}

    record SendResponse(List<Ticket> data) {}

    private final RestClient client;

    public ExpoPushClient(RestClient.Builder builder, PushProperties props) {
        RestClient.Builder configured =
                builder.clone().baseUrl(props.expoUrl()).defaultHeader("Accept", MediaType.APPLICATION_JSON_VALUE);
        if (props.accessToken() != null && !props.accessToken().isBlank()) {
            configured.defaultHeader("Authorization", "Bearer " + props.accessToken());
        }
        this.client = configured.build();
    }

    /** One ticket per message, in the same order. */
    public List<Ticket> send(List<Message> messages) {
        SendResponse response = client.post()
                .uri("/--/api/v2/push/send")
                .contentType(MediaType.APPLICATION_JSON)
                .body(messages)
                .retrieve()
                .body(SendResponse.class);
        return response == null || response.data() == null ? List.of() : response.data();
    }
}
