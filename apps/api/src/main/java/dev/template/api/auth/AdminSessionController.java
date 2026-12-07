package dev.template.api.auth;

import dev.template.api.auth.AuthDtos.SessionResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/users/{userId}/sessions")
@Tag(name = "admin-users")
@PreAuthorize("hasAuthority('users.manage')")
public class AdminSessionController {

    private final AuthService auth;
    private final AuthSessionRepository sessions;

    public AdminSessionController(AuthService auth, AuthSessionRepository sessions) {
        this.auth = auth;
        this.sessions = sessions;
    }

    @GetMapping
    @Transactional(readOnly = true)
    @Operation(operationId = "adminListUserSessions")
    public List<SessionResponse> list(@PathVariable UUID userId) {
        return sessions.findActiveByUserId(userId).stream()
                .map(s -> new SessionResponse(
                        s.getId(), s.getDeviceName(), s.getPlatform(), s.getCreatedAt(), s.getLastUsedAt(), false))
                .toList();
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "adminRevokeUserSessions", summary = "Sign the user out of every device")
    public void revokeAll(@PathVariable UUID userId) {
        auth.revokeAll(userId, RevokedReason.ADMIN, null);
    }
}
