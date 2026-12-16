package com.protectyou.claims.claim;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.protectyou.claims.reserve.ReserveCategory;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;

/**
 * Body of POST /api/claims/{id}/payments. Currency comes from the claim's market.
 * paidDate is a date like 2026-12-16 and cannot be in the future (UTC).
 */
public record PaymentRequest(
        @NotNull(message = "category is required")
        ReserveCategory category,

        @NotNull(message = "amount is required")
        @Positive(message = "amount must be greater than 0")
        @Digits(integer = 17, fraction = 2, message = "amount must have at most 17 digits and 2 decimals")
        BigDecimal amount,

        @NotNull(message = "paidDate is required")
        @PastOrPresent(message = "paidDate cannot be in the future")
        LocalDate paidDate,

        @NotNull(message = "version is required")
        Long version) {
}
