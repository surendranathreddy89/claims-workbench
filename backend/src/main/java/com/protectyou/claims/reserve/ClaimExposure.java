package com.protectyou.claims.reserve;

import java.math.BigDecimal;

/**
 * Exposure of one claim, split by reserve category.
 * <ul>
 *   <li>outstanding = latest reserve row of the category (rows are snapshots, never summed)</li>
 *   <li>paid = sum of payments</li>
 *   <li>incurred = paid + outstanding</li>
 * </ul>
 * payment has no category column yet, so all payments count as INDEMNITY and
 * expensePaid is always zero for now.
 */
public record ClaimExposure(BigDecimal indemnityOutstanding,
                            BigDecimal expenseOutstanding,
                            BigDecimal indemnityPaid,
                            BigDecimal expensePaid) {

    private static final BigDecimal ZERO_MONEY = new BigDecimal("0.00");

    public static final ClaimExposure NONE = new ClaimExposure(ZERO_MONEY, ZERO_MONEY, ZERO_MONEY, ZERO_MONEY);

    public ExposureAmounts indemnity() {
        return ExposureAmounts.of(indemnityOutstanding, indemnityPaid);
    }

    public ExposureAmounts expense() {
        return ExposureAmounts.of(expenseOutstanding, expensePaid);
    }

    public ExposureAmounts total() {
        return ExposureAmounts.of(
                indemnityOutstanding.add(expenseOutstanding),
                indemnityPaid.add(expensePaid));
    }
}
