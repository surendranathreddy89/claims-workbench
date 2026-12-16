package com.protectyou.claims.claim;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

import com.protectyou.claims.common.CurrencyCode;

/**
 * A status the claim can move to next.
 * reasonRequired: the UI must ask for a reason.
 * blockedReason: null when the move can be made now; otherwise why not yet
 * (e.g. SETTLED while reserve is still outstanding), so the UI can disable the button.
 */
public record AllowedTransition(ClaimStatus targetStatus, boolean reasonRequired, String blockedReason) {

    public static List<AllowedTransition> from(ClaimStatus current, BigDecimal totalOutstanding,
                                               CurrencyCode currency) {
        return ClaimStatusTransitions.allowedFrom(current).stream()
                .map(target -> new AllowedTransition(
                        target,
                        ClaimStatusTransitions.requiresReason(target),
                        ClaimStatusTransitions.blockedReason(target, totalOutstanding, currency)))
                .collect(Collectors.toList());
    }
}
