package com.protectyou.claims.claim;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

        ClaimStatus previous = claim.changeStatus(ClaimStatus.UNDER_REVIEW, null);

        assertThat(previous).isEqualTo(ClaimStatus.FNOL);
        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.UNDER_REVIEW);
    }

    @Test
    void rejectedTransitionLeavesStatusUnchanged() {
        Claim claim = ClaimTestData.claim(1L, 0L);

        assertThatThrownBy(() -> claim.changeStatus(ClaimStatus.CLOSED, "skip everything"))
                .isInstanceOf(InvalidStatusTransitionException.class);
        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.FNOL);
    }

    @Test
    void missingReasonLeavesStatusUnchanged() {
        Claim claim = ClaimTestData.claimIn(ClaimStatus.UNDER_REVIEW, 1L, 0L);

        assertThatThrownBy(() -> claim.changeStatus(ClaimStatus.REJECTED, null))
                .isInstanceOf(ReasonRequiredException.class);
        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.UNDER_REVIEW);
    }

    @Test
    void closedClaimCanBeReopenedWithReason() {
        Claim claim = ClaimTestData.claimIn(ClaimStatus.CLOSED, 1L, 0L);

        claim.changeStatus(ClaimStatus.REOPENED, "New damage found");

        assertThat(claim.getStatus()).isEqualTo(ClaimStatus.REOPENED);
    }
}
