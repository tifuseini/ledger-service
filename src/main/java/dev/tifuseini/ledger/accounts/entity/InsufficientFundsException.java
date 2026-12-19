package dev.tifuseini.ledger.accounts.entity;

import java.util.UUID;

public class InsufficientFundsException extends RuntimeException {

    public InsufficientFundsException(final UUID accountId) {
        super("account " + accountId + " has insufficient funds");
    }
}
