package dev.template.api.user;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Set;

public final class UserDtos {

    private UserDtos() {}

    /** Partial update: null fields are left unchanged. */
    public record UpdateProfileRequest(
            @Size(min = 1, max = 255) String name,
            @Pattern(regexp = "^[a-z]{2}(-[A-Z]{2})?$") String locale,
            @Size(min = 1, max = 64) String timezone) {}

    public record DeleteAccountRequest(@NotBlank String password) {}

    public record UpdateRolesRequest(
            @Schema(requiredMode = Schema.RequiredMode.REQUIRED) @NotEmpty
            Set<Role> roles) {}
}
