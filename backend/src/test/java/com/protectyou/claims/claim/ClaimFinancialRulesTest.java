package com.protectyou.claims.claim;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import com.protectyou.claims.common.CurrencyCode;
import com.protectyou.claims.reserve.ClaimExposure;
import com.protectyou.claims.reserve.ReserveCategory;

class ClaimFinancialRulesTest {

    private static final BigDecimal LIMIT = new BigDecimal("85000.00");

    // ------------------------------------------------------------------ status

    @ParameterizedTest
    @EnumSource(value = ClaimStatus.class, names = {"SETTLED", "CLOSED", "REJECTED"})
    void finishedClaimsBlockReservesAndPayments(ClaimStatus status) {
        assertThat(ClaimFinancialRules.allowsFinancialChanges(status)).isFalse();
        assertThat(ClaimFinancialRules.financialChangesBlockedReason(status))
                .isEqualTo("Claim is " + status + ", reserves and payments are not allowed");
        assertThatThrownBy(() -> ClaimFinancialRules.checkFinancialChangesAllowed(status))
                .isInstanceOf(FinancialChangeNotAllowedException.class)
                .hasMessage("Claim is " + status + ", reserves and payments are not allowed")
                .satisfies(ex -> assertThat(((FinancialChangeNotAllowedException) ex).getProperties())
                        .containsEntry("status", status));
    }

    @ParameterizedTest
    @EnumSource(value = ClaimStatus.class, names = {"SETTLED", "CLOSED", "REJECTED"}, mode = EnumSource.Mode.EXCLUDE)
    void activeClaimsAllowReservesAndPayments(ClaimStatus status) {
        assertThat(ClaimFinancialRules.allowsFinancialChanges(status)).isTrue();
        assertThat(ClaimFinancialRules.financialChangesBlockedReason(status)).isNull();
        assertThatCode(() -> ClaimFinancialRules.checkFinancialChangesAllowed(status)).doesNotThrowAnyException();
    }

    // ------------------------------------------------------------------ coverage limit (incurred)

    /** Paid 40,000.00 INDEMNITY + 450.00 EXPENSE; outstanding 8,450.00 INDEMNITY + 0.00 EXPENSE. Incurred 48,900.00. */
    private static final ClaimExposure PARTLY_PAID = new ClaimExposure(
            new BigDecimal("8450.00"), new BigDecimal("0.00"), new BigDecimal("40000.00"), new BigDecimal("450.00"));

    @Test
    void reserveUpToLimitIncludingPaidIsAllowed() {
        // 40,450.00 paid + 44,550.00 outstanding = exactly 85,000.00
        assertThatCode(() -> check(PARTLY_PAID, ReserveCategory.INDEMNITY, "44550.00")).doesNotThrowAnyException();
    }

    @Test
    void reserveIsRejectedWhenIncurredWouldExceedLimit() {
        // Outstanding alone (44,550.01) is far below the limit, but paid + outstanding is 85,000.01.
        assertThatThrownBy(() -> check(PARTLY_PAID, ReserveCategory.INDEMNITY, "44550.01"))
                .isInstanceOf(CoverageLimitExceededException.class)
                .hasMessage("Incurred would be SGD 85,000.01 (paid SGD 40,450.00 + outstanding SGD 44,550.01), "
                        + "above the policy coverage limit of SGD 85,000.00")
                .satisfies(ex -> assertThat(((CoverageLimitExceededException) ex).getProperties())
                        .containsEntry("newIncurred", new BigDecimal("85000.01"))
                        .containsEntry("paid", new BigDecimal("40450.00"))
                        .containsEntry("newOutstanding", new BigDecimal("44550.01"))
                        .containsEntry("coverageLimit", LIMIT)
                        .containsEntry("currency", CurrencyCode.SGD));
    }

    @Test
    void otherCategoryOutstandingCountsTowardsIncurred() {
        // Setting EXPENSE to 36,100.01 keeps INDEMNITY at 8,450.00: 40,450.00 + 8,450.00 + 36,100.01 = 85,000.01
        assertThatThrownBy(() -> check(PARTLY_PAID, ReserveCategory.EXPENSE, "36100.01"))
                .isInstanceOf(CoverageLimitExceededException.class)
                .hasMessageContaining("Incurred would be SGD 85,000.01");
        assertThatCode(() -> check(PARTLY_PAID, ReserveCategory.EXPENSE, "36100.00")).doesNotThrowAnyException();
    }

    @Test
    void loweringReserveIsAllowedEvenWhenAlreadyAboveLimit() {
        // Old data: paid 80,000.00 + outstanding 10,000.00 = 90,000.00, already above the 85,000.00 limit.
        ClaimExposure aboveLimit = new ClaimExposure(new BigDecimal("10000.00"), new BigDecimal("0.00"),
                new BigDecimal("80000.00"), new BigDecimal("0.00"));

        assertThatCode(() -> check(aboveLimit, ReserveCategory.INDEMNITY, "6000.00")).doesNotThrowAnyException();
        assertThatThrownBy(() -> check(aboveLimit, ReserveCategory.INDEMNITY, "10000.01"))
                .isInstanceOf(CoverageLimitExceededException.class);
    }

    private static void check(ClaimExposure current, ReserveCategory category, String newAmount) {
        ClaimFinancialRules.checkCoverageLimit(current, category, new BigDecimal(newAmount), LIMIT, CurrencyCode.SGD);
    }
}
