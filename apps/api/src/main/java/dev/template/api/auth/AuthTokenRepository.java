package dev.template.api.auth;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface AuthTokenRepository extends JpaRepository<AuthToken, UUID> {

    @Query(
            "select t from AuthToken t join fetch t.session s join fetch s.user where t.tokenHash = :hash and t.type = :type")
    Optional<AuthToken> findWithSessionByHash(String hash, TokenType type);

    /** Row lock: concurrent refreshes with the same token are serialized. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select t from AuthToken t where t.tokenHash = :hash and t.type = :type")
    Optional<AuthToken> findForUpdate(String hash, TokenType type);

    @Modifying
    @Query("delete from AuthToken t where t.session.id = :sessionId and t.type = :type")
    int deleteBySessionIdAndType(UUID sessionId, TokenType type);

    @Modifying
    @Query("delete from AuthToken t where t.expiresAt < :before")
    int deleteExpired(Instant before);
}
