package dev.tifuseini.ledger.transfer.boundary;

public class IdempotencyKeyConflictException extends RuntimeException {

    public IdempotencyKeyConflictException(String key) {
        super("a request with idempotency key " + key + " is already being processed, retry");
    }
}
