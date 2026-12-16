package com.protectyou.claims.claim;

import java.math.BigDecimal;

import com.protectyou.claims.reserve.ReserveCategory;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/claims/{id}/reserves.
 * amount is the NEW outstanding reserve for the category (a snapshot, not a change).
 * Currency is not sent: it always comes from the claim's market.
 */
public record ReserveAdjustmentRequest(
        @NotNull(message = "category is required")
        ReserveCategory category,

        @NotNull(message = "amount is required")
        @PositiveOrZero(message = "amount must be 0 or greater")
        @Digits(integer = 17, fraction = 2, message = "amount must have at most 17 digits and 2 decimals")
        BigDecimal amount,

        @NotBlank(message = "reason is required")
        @Size(max = 500, message = "reason must be at most 500 characters")
        String reason,

        @NotNull(message = "version is required")
        Long version) {
}
