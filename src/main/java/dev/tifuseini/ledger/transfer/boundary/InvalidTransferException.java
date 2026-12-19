package dev.tifuseini.ledger.transfer.boundary;

public class InvalidTransferException extends RuntimeException {

    public InvalidTransferException(String message) {
        super(message);
    }
}
