package dev.tifuseini.ledger.transfer.control;

import dev.tifuseini.ledger.transfer.entity.IdempotencyKey;
import org.springframework.data.jpa.repository.JpaRepository;

public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKey, String> {
}
