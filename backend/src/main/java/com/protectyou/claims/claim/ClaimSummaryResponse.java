package com.protectyou.claims.claim;

import java.math.BigDecimal;

import com.protectyou.claims.common.CurrencyCode;
import com.protectyou.claims.common.Market;
import com.protectyou.claims.common.ProductType;

/** One row of GET /api/claims. Money amounts are in the claim's currency. */
public record ClaimSummaryResponse(Long id,
                                   String claimNumber,
                                   String claimantName,
                                   ProductType type,
                                   Market market,
                                   ClaimStatus status,
                                   ClaimPriority priority,
                                   long daysOpen,
                                   BigDecimal outstanding,
                                   BigDecimal paid,
                                   BigDecimal incurred,
                                   CurrencyCode currency) {
}
