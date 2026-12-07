package dev.template.api.common.push;

import dev.template.api.common.security.CurrentUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/me/push-tokens")
@Tag(name = "me")
public class PushTokenController {

    public record RegisterPushTokenRequest(
            @NotBlank @Size(min = 1, max = 255) String token,
            @NotBlank @Pattern(regexp = "IOS|ANDROID|WEB") String platform) {}

    public record UnregisterPushTokenRequest(@NotBlank String token) {}

    private final PushService push;

    public PushTokenController(PushService push) {
        this.push = push;
    }

    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "registerPushToken", summary = "Register this device's Expo push token")
    public void register(@Valid @RequestBody RegisterPushTokenRequest body) {
        push.register(CurrentUser.get().userId(), body.token(), body.platform());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "unregisterPushToken", summary = "Forget this device's push token (on logout)")
    public void unregister(@Valid @RequestBody UnregisterPushTokenRequest body) {
        push.unregister(CurrentUser.get().userId(), body.token());
    }
}
