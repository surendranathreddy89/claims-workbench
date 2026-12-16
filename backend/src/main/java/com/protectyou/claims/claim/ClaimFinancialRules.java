package com.protectyou.claims.claim;

import static com.protectyou.claims.claim.ClaimStatus.CLOSED;
import static com.protectyou.claims.claim.ClaimStatus.REJECTED;
import static com.protectyou.claims.claim.ClaimStatus.SETTLED;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

import com.protectyou.claims.common.CurrencyCode;
import com.protectyou.claims.reserve.ClaimExposure;
import com.protectyou.claims.reserve.ReserveCategory;

/**
 * Rules for reserve adjustments and payments. Plain Java (no Spring), so it can be unit tested directly.
 * <ul>
 *   <li>No reserve or payment changes on a finished claim (SETTLED, CLOSED, REJECTED).
 *       A CLOSED claim must be REOPENED first.</li>
 *   <li>A reserve change may not take incurred (paid + outstanding, both categories) above the policy
 *       coverage limit. A change that does not raise incurred is always allowed, so a claim that is
 *       already above the limit can still be corrected downwards.</li>
 * </ul>
 * Payments need no coverage check: a payment of at most the outstanding reserve moves money from
 * outstanding to paid, so incurred stays the same.
 */
public final class ClaimFinancialRules {

    private static final Set<ClaimStatus> NO_FINANCIAL_CHANGES =
            Collections.unmodifiableSet(EnumSet.of(SETTLED, CLOSED, REJECTED));

    private ClaimFinancialRules() {
    }

    public static boolean allowsFinancialChanges(ClaimStatus status) {
        return !NO_FINANCIAL_CHANGES.contains(status);
    }

    /** Why reserves and payments are blocked for this status, or null if they are allowed. */
    public static String financialChangesBlockedReason(ClaimStatus status) {
        return allowsFinancialChanges(status) ? null
                : "Claim is " + status + ", reserves and payments are not allowed";
    }

    /** @throws FinancialChangeNotAllowedException (422) for SETTLED, CLOSED and REJECTED claims */
    public static void checkFinancialChangesAllowed(ClaimStatus status) {
        if (!allowsFinancialChanges(status)) {
            throw new FinancialChangeNotAllowedException(status);
        }
    }

    /** Outstanding of both categories after setting {@code category}'s reserve to {@code newAmount}. */
    static BigDecimal outstandingAfterReserve(ClaimExposure current, ReserveCategory category, BigDecimal newAmount) {
        BigDecimal otherOutstanding = category == ReserveCategory.INDEMNITY
                ? current.expenseOutstanding()
                : current.indemnityOutstanding();
        return newAmount.add(otherOutstanding);
    }

    /**
     * @throws CoverageLimitExceededException (422) if the new incurred is above the coverage limit
     *                                        and higher than the current incurred
     */
    public static void checkCoverageLimit(ClaimExposure current, ReserveCategory category, BigDecimal newAmount,
                                          BigDecimal coverageLimit, CurrencyCode currency) {
        BigDecimal paid = current.total().paid();
        BigDecimal newOutstanding = outstandingAfterReserve(current, category, newAmount);
        BigDecimal newIncurred = paid.add(newOutstanding);
        boolean raisesIncurred = newIncurred.compareTo(current.total().incurred()) > 0;
        if (raisesIncurred && newIncurred.compareTo(coverageLimit) > 0) {
            throw new CoverageLimitExceededException(newIncurred, paid, newOutstanding, coverageLimit, currency);
        }
    }
}
