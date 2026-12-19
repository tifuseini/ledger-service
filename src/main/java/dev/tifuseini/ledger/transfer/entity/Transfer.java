package dev.tifuseini.ledger.transfer.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import org.jspecify.annotations.Nullable;
import org.springframework.data.domain.Persistable;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Currency;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

@Entity
@Table(name = "transfers")
public class Transfer implements Persistable<UUID> {

    @Id
    private UUID id;

    @Column(nullable = false,updatable = false,length = 3)
    private Currency currency;

    @Column(nullable = false,updatable = false,precision = 19,scale = 4)
    private BigDecimal amount;

    @Column(name = "created_at", updatable = false,nullable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "transfer", cascade = CascadeType.PERSIST)
    private List<Entry> entries = new ArrayList<>();

    @Transient
    private boolean persisted;

    protected Transfer(){

    }

    public Transfer(Supplier<UUID> ids,Currency currency,BigDecimal amount,UUID fromAccountId,UUID toAccountId){
        if(amount.signum() <= 0){
            throw new IllegalArgumentException("transfer amount must be positive");
        }
        this.id = ids.get();
        this.currency = currency;
        this.amount = amount;
        this.createdAt = Instant.now();
        // two legs that cancel out -> every transfer nets to zero by construction
        this.entries.add(new Entry(ids.get(),this,fromAccountId,amount.negate(),createdAt));
        this.entries.add(new Entry(ids.get(),this,toAccountId,amount,createdAt));
    }

    public List<Entry> getEntries() {
        return Collections.unmodifiableList(entries);
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Currency getCurrency() {
        return currency;
    }

    @Override
    public @Nullable UUID getId() {
        return id;
    }

    @Override
    public boolean isNew() {
        return !persisted;
    }

    @PostPersist
    @PostLoad
    void markPersisted(){
        this.persisted = true;
    }




}
