package dev.tifuseini.ledger.transfer.boundary;

import dev.tifuseini.ledger.accounts.control.Amounts;
import dev.tifuseini.ledger.transfer.entity.Transfer;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record TransferResponse(UUID id, String currency, String amount, Instant createdAt, List<EntryResponse> entries) {

    public record EntryResponse(UUID accountId, String amount) {
    }

    static TransferResponse from(Transfer transfer) {
        List<EntryResponse> entries = transfer.getEntries().stream()
                .map(entry -> new EntryResponse(entry.getAccountId(), Amounts.format(entry.getAmount(),
                        transfer.getCurrency())))
                .toList();
        return new TransferResponse(transfer.getId(), transfer.getCurrency().getCurrencyCode(),
                Amounts.format(transfer.getAmount(), transfer.getCurrency()), transfer.getCreatedAt(), entries);
    }
}
