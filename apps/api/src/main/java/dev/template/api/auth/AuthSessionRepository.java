package dev.template.api.auth;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface AuthSessionRepository extends JpaRepository<AuthSession, UUID> {

    @Query("select s from AuthSession s where s.user.id = :userId and s.revokedAt is null order by s.lastUsedAt desc")
    List<AuthSession> findActiveByUserId(UUID userId);

    @Query("select s from AuthSession s where s.id = :id and s.user.id = :userId")
    Optional<AuthSession> findByIdAndUserId(UUID id, UUID userId);

    @Modifying
    @Query(
            "delete from AuthSession s where (s.revokedAt is not null and s.revokedAt < :before) or s.lastUsedAt < :staleBefore"
                    + " or (s.absoluteExpiresAt is not null and s.absoluteExpiresAt < :now)")
    int deleteStale(Instant before, Instant staleBefore, Instant now);
}
