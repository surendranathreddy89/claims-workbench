package com.protectyou.claims.claim;

import static com.protectyou.claims.claim.ClaimStatus.APPROVED;
import static com.protectyou.claims.claim.ClaimStatus.AWAITING_INFO;
import static com.protectyou.claims.claim.ClaimStatus.CLOSED;
import static com.protectyou.claims.claim.ClaimStatus.FNOL;
import static com.protectyou.claims.claim.ClaimStatus.IN_REPAIR;
import static com.protectyou.claims.claim.ClaimStatus.REJECTED;
import static com.protectyou.claims.claim.ClaimStatus.REOPENED;
import static com.protectyou.claims.claim.ClaimStatus.SETTLED;
import static com.protectyou.claims.claim.ClaimStatus.UNDER_REVIEW;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/**
 * Claim status rules. Plain Java (no Spring), so it can be unit tested directly.
 *
 * <pre>
 * FNOL          -> UNDER_REVIEW
 * UNDER_REVIEW  -> AWAITING_INFO, APPROVED, REJECTED
 * AWAITING_INFO -> UNDER_REVIEW
 * APPROVED      -> IN_REPAIR, SETTLED (total loss / cash settlement, no repair)
 * IN_REPAIR     -> SETTLED
 * SETTLED       -> CLOSED
 * REJECTED      -> CLOSED
 * CLOSED        -> REOPENED
 * REOPENED      -> UNDER_REVIEW
 * </pre>
 * A reason is required when moving to REJECTED, REOPENED or AWAITING_INFO.
 */
public final class ClaimStatusTransitions {

    private static final Map<ClaimStatus, Set<ClaimStatus>> ALLOWED;

    private static final Set<ClaimStatus> REASON_REQUIRED =
            Collections.unmodifiableSet(EnumSet.of(REJECTED, REOPENED, AWAITING_INFO));

    static {
        Map<ClaimStatus, Set<ClaimStatus>> allowed = new EnumMap<>(ClaimStatus.class);
        for (ClaimStatus status : ClaimStatus.values()) {
            allowed.put(status, EnumSet.noneOf(ClaimStatus.class));
        }
        allowed.get(FNOL).add(UNDER_REVIEW);
        allowed.get(UNDER_REVIEW).addAll(EnumSet.of(AWAITING_INFO, APPROVED, REJECTED));
        allowed.get(AWAITING_INFO).add(UNDER_REVIEW);
        allowed.get(APPROVED).addAll(EnumSet.of(IN_REPAIR, SETTLED));
        allowed.get(IN_REPAIR).add(SETTLED);
        allowed.get(SETTLED).add(CLOSED);
        allowed.get(REJECTED).add(CLOSED);
        allowed.get(CLOSED).add(REOPENED);
        allowed.get(REOPENED).add(UNDER_REVIEW);

        allowed.replaceAll((from, targets) -> Collections.unmodifiableSet(targets));
        ALLOWED = Collections.unmodifiableMap(allowed);
    }

    private ClaimStatusTransitions() {
    }

    /** Targets reachable from {@code from}, in enum declaration order. */
    public static Set<ClaimStatus> allowedFrom(ClaimStatus from) {
        return ALLOWED.get(from);
    }

    public static boolean isAllowed(ClaimStatus from, ClaimStatus to) {
        return ALLOWED.get(from).contains(to);
    }

    public static boolean requiresReason(ClaimStatus target) {
        return REASON_REQUIRED.contains(target);
    }

    /**
     * Validates a transition: first whether it is allowed at all, then the reason.
     *
     * @throws InvalidStatusTransitionException if from -> to is not allowed (HTTP 422)
     * @throws ReasonRequiredException if the target needs a reason and none was given (HTTP 400)
     */
    public static void check(ClaimStatus from, ClaimStatus to, String reason) {
        if (!isAllowed(from, to)) {
            throw new InvalidStatusTransitionException(from, to, allowedFrom(from));
        }
        if (requiresReason(to) && (reason == null || reason.isBlank())) {
            throw new ReasonRequiredException(to);
        }
    }
}
