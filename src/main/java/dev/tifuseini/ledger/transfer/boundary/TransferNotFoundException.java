package dev.tifuseini.ledger.transfer.boundary;

import java.util.UUID;

public class TransferNotFoundException extends RuntimeException {

    public TransferNotFoundException(UUID id) {
        super("transfer " + id + " not found");
    }
}
