package dev.tifuseini.ledger.accounts.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Persistable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Currency;
import java.util.Objects;
import java.util.UUID;

@Table
@Entity(name = "accounts")
public class Account implements Persistable<UUID> {

    @Id
    private UUID id;

    @Column(nullable = false, length = 3, updatable = false)
    private Currency currency;

    @Column(name = "balance", precision = 19, scale = 4)
    private BigDecimal balance;

    @Column(name = "created_at", nullable = false ,updatable = false)
    private Instant createdAt;

    @Transient
    private boolean persisted;

    protected Account(){

    }

    public Account(UUID id , Currency currency){
        this.id = Objects.requireNonNull(id);
        this.currency = Objects.requireNonNull(currency);
        this.balance = BigDecimal.ZERO;
        this.createdAt = Instant.now();
    }

    @Override
    public @Nullable UUID getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return !persisted;
    }

    @PostLoad
    @PostPersist
    void markPersisted(){
        this.persisted = true;
    }

    public Currency getCurrency(){
        return currency;
    }

    public BigDecimal getBalance(){
        return balance;
    }

    public Instant getCreatedAt(){
        return createdAt;
    }
}
