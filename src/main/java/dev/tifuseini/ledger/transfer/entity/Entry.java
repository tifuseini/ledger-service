package dev.tifuseini.ledger.transfer.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Persistable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "entries")
public class Entry {

    @Id
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY,optional = false)
    @JoinColumn(name = "transfer_id", nullable = false, updatable = false)
    private Transfer transfer;

    @Column(name = "account_id",nullable = false,updatable = false)
    private UUID accountId;

    @Column(nullable = false,updatable = false,precision = 19,scale = 4)
    private BigDecimal amount;

    @Column(name = "created_at",nullable = false,updatable = false)
    private Instant createdAt;

    protected Entry(){
    }

    public Entry(UUID id,Transfer transfer, UUID accountId, BigDecimal amount,Instant createdAt){
        this.id = id;
        this.transfer = transfer;
        this.accountId = accountId;
        this.amount = amount;
        this.createdAt = createdAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getAccountId() {
        return accountId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Instant getCreatedAt(){
        return createdAt;
    }
}
