package dev.template.api.auth;

import dev.template.api.user.UserResponse;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.media.Schema.RequiredMode;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** Requests and responses of {@code /api/v1/auth}. */
public final class AuthDtos {

    private AuthDtos() {}

    public record RegisterRequest(
            @NotBlank @Size(min = 1, max = 255) String name,
            @NotBlank @Email @Size(min = 1, max = 320) String email,
            @NotBlank @Size(min = 8, max = 128) String password,
            @Pattern(regexp = "^[a-z]{2}(-[A-Z]{2})?$") String locale,
            @Size(max = 64) String timezone,
            @Size(max = 255) String deviceName,

            @Schema(description = "Required unless the X-Client: web header is sent")
            Platform platform) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password,
            @Size(max = 255) String deviceName,

            @Schema(description = "Required unless the X-Client: web header is sent")
            Platform platform) {}

    public record TwoFactorLoginRequest(
            @NotBlank String challengeToken,
            @Schema(description = "6-digit TOTP code") String code,

            @Schema(description = "One of the recovery codes, instead of a TOTP code")
            String recoveryCode) {}

    public record RefreshRequest(
            @Schema(description = "Mobile only: web clients send the httpOnly cookie instead")
            String refreshToken) {}

    public record ForgotPasswordRequest(@NotBlank @Email String email) {}

    public record ResetPasswordRequest(
            @NotBlank String token,
            @NotBlank @Size(min = 8, max = 128) String password) {}

    public record VerifyEmailRequest(@NotBlank String token) {}

    public record TwoFactorConfirmRequest(
            @NotBlank @Pattern(regexp = "^\\d{6}$") String code) {}

    public record PasswordConfirmRequest(@NotBlank String password) {}

    @Schema(name = "AuthTokens")
    public record TokensResponse(
            @Schema(requiredMode = RequiredMode.REQUIRED) UUID sessionId,
            @Schema(requiredMode = RequiredMode.REQUIRED) String accessToken,
            @Schema(requiredMode = RequiredMode.REQUIRED) Instant accessTokenExpiresAt,

            @Schema(description = "Absent for web clients (sent as an httpOnly cookie)")
            String refreshToken,

            @Schema(requiredMode = RequiredMode.REQUIRED) Instant refreshTokenExpiresAt) {}

    public record AuthResponse(
            @Schema(requiredMode = RequiredMode.REQUIRED) UserResponse user,
            @Schema(requiredMode = RequiredMode.REQUIRED) TokensResponse tokens) {}

    public record LoginResponse(
            @Schema(requiredMode = RequiredMode.REQUIRED) boolean twoFactorRequired,

            @Schema(description = "Set when twoFactorRequired: send it to /auth/login/two-factor")
            String challengeToken,

            @Schema(description = "Set when twoFactorRequired is false")
            AuthResponse auth) {}

    @Schema(name = "AuthSession")
    public record SessionResponse(
            @Schema(requiredMode = RequiredMode.REQUIRED) UUID id,
            String deviceName,
            @Schema(requiredMode = RequiredMode.REQUIRED) Platform platform,
            @Schema(requiredMode = RequiredMode.REQUIRED) Instant createdAt,
            @Schema(requiredMode = RequiredMode.REQUIRED) Instant lastUsedAt,
            @Schema(requiredMode = RequiredMode.REQUIRED) boolean current) {}

    public record TwoFactorSetupResponse(
            @Schema(requiredMode = RequiredMode.REQUIRED) String secret,

            @Schema(requiredMode = RequiredMode.REQUIRED, description = "otpauth:// URI to render as a QR code")
            String otpauthUri) {}

    public record RecoveryCodesResponse(
            @Schema(requiredMode = RequiredMode.REQUIRED) List<String> recoveryCodes) {}
}
