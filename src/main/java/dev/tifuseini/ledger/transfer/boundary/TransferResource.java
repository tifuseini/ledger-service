package dev.tifuseini.ledger.transfer.boundary;

import dev.tifuseini.ledger.transfer.entity.Transfer;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;
import java.util.UUID;

@Tag(name = "Transfers")
@RestController
public class TransferResource {

    private final TransferService transferService;

    public TransferResource(TransferService transferService) {
        this.transferService = transferService;
    }

    @Operation(summary = "Move money between two customer accounts")
    @ApiResponse(responseCode = "201", description = "transfer posted, or replayed for a known idempotency key")
    @ApiResponse(responseCode = "400", description = "malformed request or missing Idempotency-Key header")
    @ApiResponse(responseCode = "404", description = "account not found")
    @ApiResponse(responseCode = "409", description = "same idempotency key is being processed, retry")
    @ApiResponse(responseCode = "422", description = "insufficient funds, currency mismatch, invalid amount or reused key")
    @PostMapping("/transfers")
    public ResponseEntity<TransferResponse> transfer(
            @RequestHeader("Idempotency-Key") @NotBlank @Size(max = 100) String idempotencyKey,
            @Valid @RequestBody TransferRequest transferRequest) {
        Transfer transfer = transferService.transfer(
                idempotencyKey,
                transferRequest.fromAccountId(),
                transferRequest.toAccountId(),
                new BigDecimal(transferRequest.amount()),
                transferRequest.currency());
        return created(transfer);
    }

    @Operation(summary = "Deposit money into a customer account from the settlement account")
    @ApiResponse(responseCode = "201", description = "deposit posted, or replayed for a known idempotency key")
    @ApiResponse(responseCode = "400", description = "malformed request or missing Idempotency-Key header")
    @ApiResponse(responseCode = "404", description = "account not found")
    @ApiResponse(responseCode = "409", description = "same idempotency key is being processed, retry")
    @ApiResponse(responseCode = "422", description = "currency mismatch, invalid amount or reused key")
    @PostMapping("/accounts/{accountId}/deposits")
    public ResponseEntity<TransferResponse> deposit(
            @PathVariable UUID accountId,
            @RequestHeader("Idempotency-Key") @NotBlank @Size(max = 100) String idempotencyKey,
            @Valid @RequestBody DepositRequest request) {
        Transfer transfer = transferService.deposit(idempotencyKey, accountId, new BigDecimal(request.amount()),
                request.currency());
        return created(transfer);
    }

    @Operation(summary = "Get a transfer with its entries")
    @ApiResponse(responseCode = "200", description = "transfer found")
    @ApiResponse(responseCode = "404", description = "no transfer with this id")
    @GetMapping("/transfers/{id}")
    public TransferResponse get(@PathVariable UUID id) {
        return TransferResponse.from(transferService.get(id));
    }

    private static ResponseEntity<TransferResponse> created(Transfer transfer) {
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath()
                .path("/transfers/{id}")
                .buildAndExpand(transfer.getId())
                .toUri();
        return ResponseEntity.created(location).body(TransferResponse.from(transfer));
    }
}
