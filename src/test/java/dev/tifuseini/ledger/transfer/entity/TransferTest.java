package dev.tifuseini.ledger.transfer.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Currency;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransferTest {

    private static final Currency GHS = Currency.getInstance("GHS");

    private final UUID from = UUID.randomUUID();
    private final UUID to = UUID.randomUUID();

    private Transfer transfer;

    @BeforeEach
    void setUp() {
        transfer = new Transfer(UUID::randomUUID, GHS, new BigDecimal("30.50"), from, to);
    }

    @Test
    void entriesCancelOut() {
        assertThat(transfer.getEntries()).hasSize(2);
        BigDecimal sum = transfer.getEntries().stream()
                .map(Entry::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertThat(sum).isEqualByComparingTo("0");
    }

    @Test
    void debitsSenderAndCreditsReceiver() {
        assertThat(transfer.getEntries())
                .anySatisfy(entry -> {
                    assertThat(entry.getAccountId()).isEqualTo(from);
                    assertThat(entry.getAmount()).isEqualByComparingTo("-30.50");
                })
                .anySatisfy(entry -> {
                    assertThat(entry.getAccountId()).isEqualTo(to);
                    assertThat(entry.getAmount()).isEqualByComparingTo("30.50");
                });
    }

    @Test
    void rejectsZeroAmount() {
        assertThatThrownBy(() -> new Transfer(UUID::randomUUID, GHS, BigDecimal.ZERO, from, to))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void entriesCannotBeChangedFromOutside() {
        assertThatThrownBy(() -> transfer.getEntries().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
