package dev.tifuseini.ledger.accounts.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.springframework.data.domain.Persistable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Currency;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "accounts")
public class Account implements Persistable<UUID> {

    @Id
    private UUID id;

    @Column(nullable = false, length = 3, updatable = false)
    private Currency currency;

    @Column(name = "balance", nullable = false, precision = 19, scale = 4)
    private BigDecimal balance;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Transient
    private boolean persisted;

    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20, updatable = false)
    private AccountType type;

    protected Account() {
    }

    public Account(UUID id, Currency currency, AccountType type) {
        this.id = Objects.requireNonNull(id);
        this.currency = Objects.requireNonNull(currency);
        this.balance = BigDecimal.ZERO;
        this.createdAt = Instant.now();
        this.type = Objects.requireNonNull(type);
    }

    /**
     * Applies one side of a transfer to this account's balance.
     *
     * @param amount
     *     signed amount, negative when money leaves the account
     * @throws InsufficientFundsException
     *     if a customer account would go below zero
     */
    public void post(BigDecimal amount) {
        BigDecimal newBalance = balance.add(amount);
        if (Objects.equals(type, AccountType.CUSTOMER) && newBalance.signum() < 0) {
            throw new InsufficientFundsException(id);
        }
        this.balance = newBalance;
    }

    @Override
    public UUID getId() {
        return id;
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

    public Currency getCurrency() {
        return currency;
    }

    public BigDecimal getBalance() {
        return balance;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public AccountType getType() {
        return type;
    }
}
