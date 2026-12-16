package com.protectyou.claims.claim;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import com.protectyou.claims.common.CurrencyCode;
import com.protectyou.claims.common.Market;
import com.protectyou.claims.common.ProductType;
import com.protectyou.claims.reserve.ExposureAmounts;

/**
 * GET /api/claims/{id}. Send version back with any change (optimistic locking).
 * allowedTransitions lists the statuses the claim can move to next.
 * financialChangesBlockedReason is null when reserves and payments are allowed, otherwise the reason
 * (e.g. "Claim is SETTLED, reserves and payments are not allowed").
 */
public record ClaimDetailResponse(Long id,
                                  String claimNumber,
                                  ProductType type,
                                  Market market,
                                  ClaimStatus status,
                                  ClaimPriority priority,
                                  LocalDate lossDate,
                                  LocalDate reportedDate,
                                  long daysOpen,
                                  String assignedAdjuster,
                                  String description,
                                  CurrencyCode currency,
                                  PolicySummary policy,
                                  ClaimantSummary claimant,
                                  Exposure exposure,
                                  List<AllowedTransition> allowedTransitions,
                                  String financialChangesBlockedReason,
                                  Long version,
                                  Instant createdAt,
                                  Instant updatedAt) {

    public record PolicySummary(Long id,
                                String policyNumber,
                                ProductType product,
                                BigDecimal coverageLimit,
                                BigDecimal excess,
                                CurrencyCode currency) {
    }

    public record ClaimantSummary(Long id, String name, String email, String phone) {
    }

    /** Split by reserve category; total = indemnity + expense. */
    public record Exposure(ExposureAmounts indemnity, ExposureAmounts expense, ExposureAmounts total) {
    }
}
