package dev.tifuseini.ledger.accounts.boundary;

import java.util.UUID;

public class AccountNotFoundException extends RuntimeException {

    public AccountNotFoundException(UUID id) {
        super("account " + id + " not found");
    }
}
