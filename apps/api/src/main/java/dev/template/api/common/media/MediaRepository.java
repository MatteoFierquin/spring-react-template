package dev.template.api.common.media;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface MediaRepository extends JpaRepository<Media, UUID> {

    @Query(
            "select m from Media m where m.ownerType = :ownerType and m.ownerId = :ownerId and m.collection = :collection"
                    + " and m.status = 'READY' order by m.position, m.createdAt")
    List<Media> findReady(String ownerType, UUID ownerId, String collection);

    @Query(
            "select m from Media m where m.ownerType = :ownerType and m.ownerId in :ownerIds and m.collection = :collection"
                    + " and m.status = 'READY' order by m.position, m.createdAt")
    List<Media> findReadyForOwners(String ownerType, List<UUID> ownerIds, String collection);

    @Query("select m from Media m where m.ownerType = :ownerType and m.ownerId = :ownerId")
    List<Media> findAllByOwner(String ownerType, UUID ownerId);

    @Query("select coalesce(max(m.position), -1) from Media m where m.ownerType = :ownerType and m.ownerId = :ownerId"
            + " and m.collection = :collection and m.status = 'READY'")
    int maxPosition(String ownerType, UUID ownerId, String collection);

    @Query("select m from Media m where m.status = 'PENDING' and m.createdAt < :before")
    List<Media> findPendingCreatedBefore(Instant before);
}
