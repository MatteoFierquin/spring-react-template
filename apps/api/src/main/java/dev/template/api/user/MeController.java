package dev.template.api.user;

import dev.template.api.common.security.CurrentUser;
import dev.template.api.user.UserDtos.DeleteAccountRequest;
import dev.template.api.user.UserDtos.UpdateProfileRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** The signed-in user's own account. Reading it is {@code GET /auth/me}. */
@RestController
@RequestMapping("/api/v1/me")
@Tag(name = "me")
public class MeController {

    private final UserService users;

    public MeController(UserService users) {
        this.users = users;
    }

    @PatchMapping
    @Operation(operationId = "updateProfile", summary = "Update name, language or time zone")
    public UserResponse update(@Valid @RequestBody UpdateProfileRequest body) {
        return users.updateProfile(CurrentUser.get().userId(), body);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "deleteAccount", summary = "Delete the account and everything it owns")
    public void delete(@Valid @RequestBody DeleteAccountRequest body) {
        users.deleteOwnAccount(CurrentUser.get().userId(), body.password());
    }
}
