package dev.tifuseini.ledger.transfer.boundary;

public class IdempotencyKeyReusedException extends RuntimeException {

    public IdempotencyKeyReusedException(String key) {
        super("idempotency key " + key + " was already used for a different request");
    }
}
