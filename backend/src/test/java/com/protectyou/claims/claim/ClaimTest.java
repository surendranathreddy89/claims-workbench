package com.protectyou.claims.claim;

import static com.protectyou.claims.claim.ClaimTestData.NOTHING_OUTSTANDING;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;

class ClaimTest {

    @Test
    void newClaimStartsInFnolWithTypeAndMarketFromPolicy() {
        Claim claim = ClaimTestData.claim(1L, 0L);

        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.FNOL);
        assertThat(claim.getType()).isEqualTo(claim.getPolicy().getProduct());
        assertThat(claim.getMarket()).isEqualTo(claim.getPolicy().getMarket());
    }

    @Test
    void changeStatusReturnsPreviousStatus() {
        Claim claim = ClaimTestData.claim(1L, 0L);

        ClaimStatus previous = claim.changeStatus(ClaimStatus.UNDER_REVIEW, null, NOTHING_OUTSTANDING);

        assertThat(previous).isEqualTo(ClaimStatus.FNOL);
        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.UNDER_REVIEW);
    }

    @Test
    void rejectedTransitionLeavesStatusUnchanged() {
        Claim claim = ClaimTestData.claim(1L, 0L);

        assertThatThrownBy(() -> claim.changeStatus(ClaimStatus.CLOSED, "skip everything", NOTHING_OUTSTANDING))
                .isInstanceOf(InvalidStatusTransitionException.class);
        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.FNOL);
    }

    @Test
    void missingReasonLeavesStatusUnchanged() {
        Claim claim = ClaimTestData.claimIn(ClaimStatus.UNDER_REVIEW, 1L, 0L);

        assertThatThrownBy(() -> claim.changeStatus(ClaimStatus.REJECTED, null, NOTHING_OUTSTANDING))
                .isInstanceOf(ReasonRequiredException.class);
        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.UNDER_REVIEW);
    }

    @Test
    void cannotSettleWithReserveOutstandingAndStatusStaysApproved() {
        Claim claim = ClaimTestData.claimIn(ClaimStatus.APPROVED, 1L, 0L);

        assertThatThrownBy(() -> claim.changeStatus(ClaimStatus.SETTLED, null, new BigDecimal("8450.00")))
                .isInstanceOf(OutstandingReserveException.class)
                .hasMessageContaining("SGD 8,450.00");   // currency taken from the claim's market (SG)
        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.APPROVED);
    }

    @Test
    void closedClaimCanBeReopenedWithReason() {
        Claim claim = ClaimTestData.claimIn(ClaimStatus.CLOSED, 1L, 0L);

        claim.changeStatus(ClaimStatus.REOPENED, "New damage found", NOTHING_OUTSTANDING);

        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.REOPENED);
    }
}
