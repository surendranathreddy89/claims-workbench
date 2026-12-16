package com.protectyou.claims.reserve;

import java.math.BigDecimal;

/** incurred = paid + outstanding. */
public record ExposureAmounts(BigDecimal outstanding, BigDecimal paid, BigDecimal incurred) {

    public static ExposureAmounts of(BigDecimal outstanding, BigDecimal paid) {
        return new ExposureAmounts(outstanding, paid, paid.add(outstanding));
    }
}
