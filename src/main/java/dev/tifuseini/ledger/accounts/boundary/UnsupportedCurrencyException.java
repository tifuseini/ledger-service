package dev.tifuseini.ledger.accounts.boundary;

public class UnsupportedCurrencyException extends RuntimeException {

    public UnsupportedCurrencyException(String currencyCode) {
        super("currency " + currencyCode + " is not supported");
    }
}
