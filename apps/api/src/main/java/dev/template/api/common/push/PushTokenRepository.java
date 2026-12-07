package dev.template.api.common.push;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.transaction.annotation.Transactional;

public interface PushTokenRepository extends JpaRepository<PushToken, UUID> {

    Optional<PushToken> findByToken(String token);

    List<PushToken> findByUserId(UUID userId);

    @Modifying
    @Transactional
    @Query("delete from PushToken t where t.token in :tokens")
    int deleteByTokenIn(Collection<String> tokens);

    @Modifying
    @Query("delete from PushToken t where t.userId = :userId and t.token = :token")
    int deleteByUserIdAndToken(UUID userId, String token);
}
