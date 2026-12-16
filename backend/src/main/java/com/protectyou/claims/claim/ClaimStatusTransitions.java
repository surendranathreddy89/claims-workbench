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

import java.math.BigDecimal;
import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import com.protectyou.claims.common.CurrencyCode;
import com.protectyou.claims.common.MoneyFormat;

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
 * SETTLED and CLOSED are only possible when the total outstanding reserve is 0.
 */
public final class ClaimStatusTransitions {

    private static final Map<ClaimStatus, Set<ClaimStatus>> ALLOWED;

    private static final Set<ClaimStatus> REASON_REQUIRED =
            Collections.unmodifiableSet(EnumSet.of(REJECTED, REOPENED, AWAITING_INFO));

    private static final Set<ClaimStatus> ZERO_OUTSTANDING_REQUIRED =
            Collections.unmodifiableSet(EnumSet.of(SETTLED, CLOSED));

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

    public static boolean requiresZeroOutstanding(ClaimStatus target) {
        return ZERO_OUTSTANDING_REQUIRED.contains(target);
    }

    /**
     * Why moving to {@code target} is blocked right now by the outstanding reserve, or null if it is not.
     * Used for allowedTransitions in the claim details.
     */
    public static String blockedReason(ClaimStatus target, BigDecimal totalOutstanding, CurrencyCode currency) {
        if (requiresZeroOutstanding(target) && totalOutstanding.signum() != 0) {
            return zeroOutstandingMessage(target, totalOutstanding, currency);
        }
        return null;
    }

    static String zeroOutstandingMessage(ClaimStatus target, BigDecimal totalOutstanding, CurrencyCode currency) {
        return "Claim can only move to " + target + " when total outstanding is 0. Outstanding now: "
                + MoneyFormat.format(currency, totalOutstanding) + ". Pay or release the remaining reserve first.";
    }

    /**
     * Validates a transition, in this order:
     * allowed at all (422), reason present when required (400), outstanding is 0 for SETTLED/CLOSED (422).
     *
     * @throws InvalidStatusTransitionException if from -> to is not allowed
     * @throws ReasonRequiredException if the target needs a reason and none was given
     * @throws OutstandingReserveException if the target needs zero outstanding and there is some
     */
    public static void check(ClaimStatus from, ClaimStatus to, String reason,
                             BigDecimal totalOutstanding, CurrencyCode currency) {
        if (!isAllowed(from, to)) {
            throw new InvalidStatusTransitionException(from, to, allowedFrom(from));
        }
        if (requiresReason(to) && (reason == null || reason.isBlank())) {
            throw new ReasonRequiredException(to);
        }
        if (requiresZeroOutstanding(to) && totalOutstanding.signum() != 0) {
            throw new OutstandingReserveException(to, totalOutstanding, currency);
        }
    }
}
