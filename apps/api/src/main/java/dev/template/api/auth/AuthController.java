package dev.template.api.auth;

import dev.template.api.auth.AuthDtos.AuthResponse;
import dev.template.api.auth.AuthDtos.ForgotPasswordRequest;
import dev.template.api.auth.AuthDtos.LoginRequest;
import dev.template.api.auth.AuthDtos.LoginResponse;
import dev.template.api.auth.AuthDtos.PasswordConfirmRequest;
import dev.template.api.auth.AuthDtos.RecoveryCodesResponse;
import dev.template.api.auth.AuthDtos.RefreshRequest;
import dev.template.api.auth.AuthDtos.RegisterRequest;
import dev.template.api.auth.AuthDtos.ResetPasswordRequest;
import dev.template.api.auth.AuthDtos.SessionResponse;
import dev.template.api.auth.AuthDtos.TokensResponse;
import dev.template.api.auth.AuthDtos.TwoFactorConfirmRequest;
import dev.template.api.auth.AuthDtos.TwoFactorLoginRequest;
import dev.template.api.auth.AuthDtos.TwoFactorSetupResponse;
import dev.template.api.auth.AuthDtos.VerifyEmailRequest;
import dev.template.api.common.security.ClientIp;
import dev.template.api.common.security.CurrentUser;
import dev.template.api.common.security.UserPrincipal;
import dev.template.api.user.User;
import dev.template.api.user.UserMapper;
import dev.template.api.user.UserRepository;
import dev.template.api.user.UserResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "auth")
public class AuthController {

    private final AuthService auth;
    private final PasswordResetService passwordReset;
    private final EmailVerificationService emailVerification;
    private final TwoFactorService twoFactor;
    private final AuthCookies cookies;
    private final UserRepository users;
    private final UserMapper userMapper;

    public AuthController(
            AuthService auth,
            PasswordResetService passwordReset,
            EmailVerificationService emailVerification,
            TwoFactorService twoFactor,
            AuthCookies cookies,
            UserRepository users,
            UserMapper userMapper) {
        this.auth = auth;
        this.passwordReset = passwordReset;
        this.emailVerification = emailVerification;
        this.twoFactor = twoFactor;
        this.cookies = cookies;
        this.users = users;
        this.userMapper = userMapper;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @SecurityRequirements
    @Operation(operationId = "register", summary = "Create an account, send the verification email, sign in")
    public AuthResponse register(
            @Valid @RequestBody RegisterRequest body, HttpServletRequest request, HttpServletResponse response) {
        AuthService.LoginOutcome outcome = auth.register(body, ClientInfo.of(request));
        return new AuthResponse(userMapper.toResponse(outcome.user()), tokens(outcome.tokens(), response));
    }

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(operationId = "login", summary = "Sign in; may require a second (2FA) step")
    public LoginResponse login(
            @Valid @RequestBody LoginRequest body, HttpServletRequest request, HttpServletResponse response) {
        AuthService.LoginOutcome outcome = auth.login(body, ClientInfo.of(request));
        if (outcome.challengeToken() != null) {
            return new LoginResponse(true, outcome.challengeToken(), null);
        }
        return new LoginResponse(
                false,
                null,
                new AuthResponse(userMapper.toResponse(outcome.user()), tokens(outcome.tokens(), response)));
    }

    @PostMapping("/login/two-factor")
    @SecurityRequirements
    @Operation(operationId = "loginTwoFactor", summary = "Second login step: TOTP or recovery code")
    public AuthResponse loginTwoFactor(
            @Valid @RequestBody TwoFactorLoginRequest body, HttpServletRequest request, HttpServletResponse response) {
        AuthService.LoginOutcome outcome = auth.loginTwoFactor(body, ClientInfo.of(request));
        return new AuthResponse(userMapper.toResponse(outcome.user()), tokens(outcome.tokens(), response));
    }

    @PostMapping("/refresh")
    @SecurityRequirements
    @Operation(
            operationId = "refreshTokens",
            summary = "Rotate the refresh token (body for mobile, httpOnly cookie for web)")
    public TokensResponse refresh(
            @RequestBody(required = false) RefreshRequest body,
            HttpServletRequest request,
            HttpServletResponse response) {
        String refreshToken = body != null && body.refreshToken() != null ? body.refreshToken() : cookies.read(request);
        try {
            return tokens(auth.refresh(refreshToken, ClientInfo.of(request)), response);
        } catch (RuntimeException e) {
            if (body == null || body.refreshToken() == null) cookies.clear(response);
            throw e;
        }
    }

    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "logout", summary = "Revoke the current session")
    public void logout(HttpServletResponse response) {
        auth.logout(CurrentUser.get());
        cookies.clear(response);
    }

    @GetMapping("/sessions")
    @Operation(operationId = "listSessions", summary = "Signed-in devices")
    public List<SessionResponse> sessions() {
        return auth.sessions(CurrentUser.get());
    }

    @DeleteMapping("/sessions/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "revokeSession", summary = "Sign a device out")
    public void revokeSession(@PathVariable UUID id) {
        auth.revokeSession(CurrentUser.get(), id);
    }

    @DeleteMapping("/sessions")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "revokeOtherSessions", summary = "Sign out everywhere except this device")
    public void revokeOtherSessions() {
        auth.revokeOtherSessions(CurrentUser.get());
    }

    @PostMapping("/password/forgot")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @SecurityRequirements
    @Operation(operationId = "forgotPassword", summary = "Email a reset link (always 202)")
    public void forgotPassword(@Valid @RequestBody ForgotPasswordRequest body, HttpServletRequest request) {
        passwordReset.forgot(body.email(), ClientIp.of(request));
    }

    @PostMapping("/password/reset")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirements
    @Operation(operationId = "resetPassword", summary = "Set a new password and revoke every session")
    public void resetPassword(@Valid @RequestBody ResetPasswordRequest body) {
        passwordReset.reset(body.token(), body.password());
    }

    @PostMapping("/email/verify")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @SecurityRequirements
    @Operation(operationId = "verifyEmail", summary = "Confirm the email address with the emailed token")
    public void verifyEmail(@Valid @RequestBody VerifyEmailRequest body) {
        emailVerification.verify(body.token());
    }

    @PostMapping("/email/verification-notification")
    @ResponseStatus(HttpStatus.ACCEPTED)
    @Operation(operationId = "resendVerificationEmail", summary = "Send the verification email again")
    public void resendVerification(HttpServletRequest request) {
        emailVerification.resend(CurrentUser.get().userId(), ClientIp.of(request));
    }

    @PostMapping("/two-factor/enable")
    @Operation(operationId = "enableTwoFactor", summary = "Start 2FA setup: secret + otpauth URI for the QR code")
    public TwoFactorSetupResponse enableTwoFactor() {
        return twoFactor.enable(CurrentUser.get().userId());
    }

    @PostMapping("/two-factor/confirm")
    @Operation(operationId = "confirmTwoFactor", summary = "Activate 2FA with a first code; returns recovery codes")
    public RecoveryCodesResponse confirmTwoFactor(@Valid @RequestBody TwoFactorConfirmRequest body) {
        return twoFactor.confirm(CurrentUser.get().userId(), body.code());
    }

    @DeleteMapping("/two-factor")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "disableTwoFactor", summary = "Turn 2FA off (password required)")
    public void disableTwoFactor(@Valid @RequestBody PasswordConfirmRequest body) {
        twoFactor.disable(CurrentUser.get().userId(), body.password());
    }

    @GetMapping("/me")
    @Transactional(readOnly = true)
    @Operation(operationId = "getCurrentUser", summary = "The signed-in user")
    public UserResponse me() {
        UserPrincipal principal = CurrentUser.get();
        User user = users.findById(principal.userId()).orElseThrow();
        return userMapper.toResponse(user);
    }

    /** Web sessions get the refresh token as a cookie, never in the body. */
    private TokensResponse tokens(IssuedTokens issued, HttpServletResponse response) {
        boolean web = issued.platform() == Platform.WEB;
        if (web) cookies.write(response, issued.refreshToken(), issued.refreshTokenExpiresAt());
        return new TokensResponse(
                issued.sessionId(),
                issued.accessToken(),
                issued.accessTokenExpiresAt(),
                web ? null : issued.refreshToken(),
                issued.refreshTokenExpiresAt());
    }
}
