package dev.tifuseini.ledger.accounts.boundary;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

public record OpenAccountRequest(
        @Schema(description = "ISO 4217 currency code", example = "GHS", allowableValues = {"GHS", "USD", "EUR"})
        @NotBlank String currency
) {
}
