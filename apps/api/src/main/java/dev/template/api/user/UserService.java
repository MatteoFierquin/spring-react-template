package dev.template.api.user;

import dev.template.api.common.error.ApiException;
import dev.template.api.common.web.PageRequests;
import dev.template.api.common.web.PageResponse;
import dev.template.api.user.UserDtos.UpdateProfileRequest;
import jakarta.persistence.criteria.JoinType;
import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Profile and administration of users. Always go through {@code users.save(...)} after a change:
 * JaVers audits the repository calls, not Hibernate dirty checking.
 */
@Service
public class UserService {

    private static final Set<String> SORTS = Set.of("createdAt", "email", "name");

    private final UserRepository users;
    private final UserMapper mapper;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher events;

    public UserService(
            UserRepository users,
            UserMapper mapper,
            PasswordEncoder passwordEncoder,
            ApplicationEventPublisher events) {
        this.users = users;
        this.mapper = mapper;
        this.passwordEncoder = passwordEncoder;
        this.events = events;
    }

    public User get(UUID id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound(UserErrors.NOT_FOUND));
    }

    @Transactional(readOnly = true)
    public UserResponse getResponse(UUID id) {
        return mapper.toResponse(get(id));
    }

    @Transactional
    public UserResponse updateProfile(UUID userId, UpdateProfileRequest request) {
        User user = get(userId);
        if (request.name() != null) user.setName(request.name().trim());
        if (request.locale() != null) user.setLocale(request.locale());
        if (request.timezone() != null) {
            try {
                ZoneId.of(request.timezone());
            } catch (DateTimeException e) {
                throw ApiException.field("timezone", "invalid");
            }
            user.setTimezone(request.timezone());
        }
        return mapper.toResponse(users.save(user));
    }

    @Transactional
    public void deleteOwnAccount(UUID userId, String password) {
        User user = get(userId);
        if (!passwordEncoder.matches(password, user.getPasswordHash())) {
            throw ApiException.field("password", "invalid");
        }
        delete(user);
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> search(String q, Role role, int page, int size, String sort) {
        Specification<User> spec = (root, query, cb) -> cb.conjunction();
        if (q != null && !q.isBlank()) {
            String like = "%" + q.trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) ->
                    cb.or(cb.like(root.get("email"), like), cb.like(cb.lower(root.get("name")), like)));
        }
        if (role != null) {
            spec = spec.and((root, query, cb) -> {
                query.distinct(true);
                return cb.equal(root.join("roles", JoinType.INNER), role);
            });
        }
        var pageable = PageRequests.of(page, size, sort, SORTS, "-createdAt");
        return PageResponse.of(users.findAll(spec, pageable), mapper::toResponse);
    }

    @Transactional
    public UserResponse updateRoles(UUID userId, Set<Role> roles) {
        User user = get(userId);
        if (user.getRoles().contains(Role.ADMIN) && !roles.contains(Role.ADMIN)) {
            guardLastAdmin();
        }
        user.setRoles(roles);
        users.save(user);
        events.publishEvent(new UserEvents.RolesChanged(userId));
        return mapper.toResponse(user);
    }

    @Transactional
    public void deleteById(UUID userId) {
        delete(get(userId));
    }

    private void delete(User user) {
        if (user.getRoles().contains(Role.ADMIN)) guardLastAdmin();
        events.publishEvent(new UserEvents.Deleting(user.getId()));
        users.delete(user);
    }

    /** There must always be at least one admin left. */
    private void guardLastAdmin() {
        if (users.countByRole(Role.ADMIN) <= 1) throw ApiException.conflict(UserErrors.LAST_ADMIN);
    }

    /** Creates the user if needed, then grants ADMIN. Returns true if the user was created. */
    @Transactional
    public boolean grantAdmin(String email, String name, String password) {
        String normalized = User.normalizeEmail(email);
        User user = users.findByEmail(normalized).orElse(null);
        boolean created = user == null;
        if (created) {
            user = new User(normalized, name, passwordEncoder.encode(password));
            user.setEmailVerifiedAt(java.time.Instant.now());
        }
        user.getRoles().add(Role.ADMIN);
        users.save(user);
        if (!created) events.publishEvent(new UserEvents.RolesChanged(user.getId()));
        return created;
    }
}
