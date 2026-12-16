package com.protectyou.claims.claim;

import java.util.List;
import java.util.stream.Collectors;

/** A status the claim can move to next, and whether the UI must ask for a reason. */
public record AllowedTransition(ClaimStatus targetStatus, boolean reasonRequired) {

    public static List<AllowedTransition> from(ClaimStatus current) {
        return ClaimStatusTransitions.allowedFrom(current).stream()
                .map(target -> new AllowedTransition(target, ClaimStatusTransitions.requiresReason(target)))
                .collect(Collectors.toList());
    }
}
