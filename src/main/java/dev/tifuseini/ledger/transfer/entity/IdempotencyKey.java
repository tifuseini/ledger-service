package dev.tifuseini.ledger.transfer.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "idempotency_keys")
public class IdempotencyKey implements Persistable<String> {

    @Id
    @Column(name = "idempotency_key", length = 100)
    private String key;

    @Column(nullable = false, updatable = false, length = 200)
    private String fingerprint;

    @Column(name = "transfer_id", nullable = false, updatable = false)
    private UUID transferId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Transient
    private boolean persisted;

    protected IdempotencyKey() {
    }

    public IdempotencyKey(String key, String fingerprint, UUID transferId) {
        this.key = key;
        this.fingerprint = fingerprint;
        this.transferId = transferId;
        this.createdAt = Instant.now();
    }

    @Override
    public String getId() {
        return key;
    }

    @Override
    public boolean isNew() {
        return !persisted;
    }

    @PostLoad
    @PostPersist
    void markPersisted() {
        this.persisted = true;
    }

    public String getFingerprint() {
        return fingerprint;
    }

    public UUID getTransferId() {
        return transferId;
    }
}
