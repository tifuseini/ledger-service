package dev.tifuseini.ledger.accounts.boundary;

import dev.tifuseini.ledger.accounts.entity.Account;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.RoundingMode;
import java.time.Instant;
import java.util.Currency;
import java.util.UUID;

public record AccountResponse(
        UUID id,
        @Schema(example = "GHS") String currency,
        @Schema(description = "exact decimal as a string, scaled to the currency's minor units", example = "0.00") String balance,
        Instant createdAt
) {

    static AccountResponse from(Account account){
        Currency currency = account.getCurrency();

        String balance = account.getBalance()
                .setScale(currency.getDefaultFractionDigits(), RoundingMode.UNNECESSARY).toPlainString();

        return new AccountResponse(account.getId(),currency.getCurrencyCode(),balance,account.getCreatedAt());
    }
}
