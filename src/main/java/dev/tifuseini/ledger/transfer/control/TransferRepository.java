package dev.tifuseini.ledger.transfer.control;

import dev.tifuseini.ledger.transfer.entity.Transfer;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface TransferRepository extends JpaRepository<Transfer, UUID> {

    @EntityGraph(attributePaths = "entries")
    Optional<Transfer> findWithEntriesById(UUID id);

}
