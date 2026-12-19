package dev.tifuseini.ledger.transfer.boundary;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record DepositRequest(
        @Schema(description = "positive decimal as a string", example = "100.00")
        @NotBlank @Pattern(regexp = "\\d{1,15}(\\.\\d{1,4})?") String amount,
        @Schema(example = "GHS") @NotBlank String currency) {
}
