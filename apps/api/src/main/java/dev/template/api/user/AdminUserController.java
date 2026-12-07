package dev.template.api.user;

import dev.template.api.common.web.PageResponse;
import dev.template.api.user.UserDtos.UpdateRolesRequest;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin/users")
@Tag(name = "admin-users")
@PreAuthorize("hasAuthority('users.manage')")
public class AdminUserController {

    private final UserService users;

    public AdminUserController(UserService users) {
        this.users = users;
    }

    @GetMapping
    @Operation(operationId = "adminListUsers", summary = "Search users")
    public PageResponse<UserResponse> list(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) Role role,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "-createdAt") String sort) {
        return users.search(q, role, page, size, sort);
    }

    @GetMapping("/{id}")
    @Operation(operationId = "adminGetUser")
    public UserResponse get(@PathVariable UUID id) {
        return users.getResponse(id);
    }

    @PutMapping("/{id}/roles")
    @Operation(operationId = "adminUpdateUserRoles", summary = "Replace the user's roles")
    public UserResponse updateRoles(@PathVariable UUID id, @Valid @RequestBody UpdateRolesRequest body) {
        return users.updateRoles(id, body.roles());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(operationId = "adminDeleteUser")
    public void delete(@PathVariable UUID id) {
        users.deleteById(id);
    }
}
