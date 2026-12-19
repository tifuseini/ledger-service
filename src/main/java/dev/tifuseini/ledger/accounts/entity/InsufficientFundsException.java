package dev.tifuseini.ledger.accounts.entity;

import java.util.UUID;

public class InsufficientFundsException extends RuntimeException{

    public InsufficientFundsException(final UUID accountID){
        super("account " + accountID + " has insufficient funds ");
    }
}
