package dev.tifuseini.ledger.accounts.control;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Currency;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AmountsTest {

    private static final Currency GHS = Currency.getInstance("GHS");

    @Test
    void formatsToTheCurrencyMinorUnits() {
        assertThat(Amounts.format(new BigDecimal("30.5000"), GHS)).isEqualTo("30.50");
    }

    @Test
    void neverUsesScientificNotation() {
        assertThat(Amounts.format(new BigDecimal("1E+3"), GHS)).isEqualTo("1000.00");
    }

    @Test
    void refusesToRoundSilently() {
        assertThatThrownBy(() -> Amounts.format(new BigDecimal("1.2345"), GHS))
                .isInstanceOf(ArithmeticException.class);
    }
}
