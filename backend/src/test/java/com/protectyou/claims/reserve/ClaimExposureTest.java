package com.protectyou.claims.reserve;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class ClaimExposureTest {

    @Test
    void claim7FromSeedData() {
        // Latest INDEMNITY reserve 850,000.00 (after 850k -> 1.25m -> 850k), EXPENSE 45,000.00, paid 400,000.00
        ClaimExposure exposure = new ClaimExposure(
                new BigDecimal("850000.00"), new BigDecimal("45000.00"),
                new BigDecimal("400000.00"), new BigDecimal("0.00"));

        assertThat(exposure.indemnity()).isEqualTo(new ExposureAmounts(
                new BigDecimal("850000.00"), new BigDecimal("400000.00"), new BigDecimal("1250000.00")));
        assertThat(exposure.expense()).isEqualTo(new ExposureAmounts(
                new BigDecimal("45000.00"), new BigDecimal("0.00"), new BigDecimal("45000.00")));
        assertThat(exposure.total()).isEqualTo(new ExposureAmounts(
                new BigDecimal("895000.00"), new BigDecimal("400000.00"), new BigDecimal("1295000.00")));
    }

    @Test
    void claim21WithExpensePaid() {
        // INDEMNITY: latest reserve 1,900,000.00, paid 500,000.00
        // EXPENSE:   latest reserve    25,000.00, paid  35,000.00 (V3 loss adjuster invoice)
        ClaimExposure exposure = new ClaimExposure(
                new BigDecimal("1900000.00"), new BigDecimal("25000.00"),
                new BigDecimal("500000.00"), new BigDecimal("35000.00"));

        assertThat(exposure.indemnity()).isEqualTo(new ExposureAmounts(
                new BigDecimal("1900000.00"), new BigDecimal("500000.00"), new BigDecimal("2400000.00")));
        assertThat(exposure.expense()).isEqualTo(new ExposureAmounts(
                new BigDecimal("25000.00"), new BigDecimal("35000.00"), new BigDecimal("60000.00")));
        assertThat(exposure.total()).isEqualTo(new ExposureAmounts(
                new BigDecimal("1925000.00"), new BigDecimal("535000.00"), new BigDecimal("2460000.00")));
    }

    @Test
    void noneIsZeroWithScaleTwo() {
        assertThat(ClaimExposure.NONE.total().incurred()).isEqualTo(new BigDecimal("0.00"));
    }
}
