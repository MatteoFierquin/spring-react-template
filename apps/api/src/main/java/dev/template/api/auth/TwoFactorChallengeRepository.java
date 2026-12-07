package dev.template.api.auth;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

public interface TwoFactorChallengeRepository extends JpaRepository<TwoFactorChallenge, UUID> {

    @Query("select c from TwoFactorChallenge c join fetch c.user where c.tokenHash = :hash")
    Optional<TwoFactorChallenge> findByTokenHash(String hash);

    @Modifying
    @Query("delete from TwoFactorChallenge c where c.expiresAt < :before")
    int deleteExpired(Instant before);
}
