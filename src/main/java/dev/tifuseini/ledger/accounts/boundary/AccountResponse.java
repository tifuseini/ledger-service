package dev.tifuseini.ledger.accounts.boundary;

import dev.tifuseini.ledger.accounts.control.Amounts;
import dev.tifuseini.ledger.accounts.entity.Account;
import dev.tifuseini.ledger.accounts.entity.AccountType;
import io.swagger.v3.oas.annotations.media.Schema;

import java.math.RoundingMode;
import java.time.Instant;
import java.util.Currency;
import java.util.UUID;

public record AccountResponse(
        UUID id,
        @Schema(example = "GHS") String currency,
        @Schema(description = "exact decimal as a string, scaled to the currency's minor units", example = "0.00") String balance,
        Instant createdAt,
        AccountType type
) {

    static AccountResponse from(Account account){

        return new AccountResponse(
                account.getId(),
                account.getCurrency().getCurrencyCode(),
                Amounts.format(account.getBalance(),account.getCurrency()),
                account.getCreatedAt(),
                account.getType());
    }
}
