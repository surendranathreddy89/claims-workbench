package com.protectyou.claims.claim;

import java.math.BigDecimal;
import java.time.LocalDate;

import org.springframework.test.util.ReflectionTestUtils;

import com.protectyou.claims.common.Market;
import com.protectyou.claims.common.ProductType;
import com.protectyou.claims.party.Party;
import com.protectyou.claims.party.PartyType;
import com.protectyou.claims.policy.Policy;

/** Builds in-memory claims for unit tests (no database). */
final class ClaimTestData {

    static final BigDecimal NOTHING_OUTSTANDING = new BigDecimal("0.00");

    private ClaimTestData() {
    }

    /** A new FNOL claim with id and version set as if loaded from the DB. */
    static Claim claim(Long id, Long version) {
        Policy policy = new Policy("POL-SG-MTR-100101", ProductType.MOTOR, Market.SG,
                new BigDecimal("85000.00"), new BigDecimal("1000.00"));
        Party claimant = new Party(PartyType.CLAIMANT, "Tan Wei Ming", "tan.weiming@example.com", "+65 9123 4567");
        Claim claim = new Claim("CLM-MTR-SG-2026-000001", policy, claimant, ClaimPriority.MEDIUM,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 2), "Rear-end collision");
        ReflectionTestUtils.setField(claim, "id", id);
        ReflectionTestUtils.setField(claim, "version", version);
        return claim;
    }

    /** Walks the claim to the given status through allowed transitions only. */
    static Claim claimIn(ClaimStatus status, Long id, Long version) {
        Claim claim = claim(id, version);
        for (ClaimStatus step : pathTo(status)) {
            claim.changeStatus(step, "test", NOTHING_OUTSTANDING);
        }
        return claim;
    }

    private static ClaimStatus[] pathTo(ClaimStatus status) {
        switch (status) {
            case FNOL:
                return new ClaimStatus[] {};
            case UNDER_REVIEW:
                return new ClaimStatus[] {ClaimStatus.UNDER_REVIEW};
            case APPROVED:
                return new ClaimStatus[] {ClaimStatus.UNDER_REVIEW, ClaimStatus.APPROVED};
            case SETTLED:
                return new ClaimStatus[] {ClaimStatus.UNDER_REVIEW, ClaimStatus.APPROVED, ClaimStatus.SETTLED};
            case REJECTED:
                return new ClaimStatus[] {ClaimStatus.UNDER_REVIEW, ClaimStatus.REJECTED};
            case CLOSED:
                return new ClaimStatus[] {ClaimStatus.UNDER_REVIEW, ClaimStatus.REJECTED, ClaimStatus.CLOSED};
            case REOPENED:
                return new ClaimStatus[] {ClaimStatus.UNDER_REVIEW, ClaimStatus.REJECTED, ClaimStatus.CLOSED,
                        ClaimStatus.REOPENED};
            default:
                throw new IllegalArgumentException("No test path to " + status);
        }
    }
}
