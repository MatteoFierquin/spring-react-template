package dev.template.api.example;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

public interface NoteRepository extends JpaRepository<Note, UUID>, JpaSpecificationExecutor<Note> {

    @Query("select n.ownerId from Note n where n.id = :id")
    Optional<UUID> findOwnerId(UUID id);

    @Query("select n.id from Note n where n.ownerId = :ownerId")
    List<UUID> findIdsByOwnerId(UUID ownerId);

    long countByOwnerId(UUID ownerId);
}
