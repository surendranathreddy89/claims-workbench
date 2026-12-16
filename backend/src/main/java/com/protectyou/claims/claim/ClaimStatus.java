package com.protectyou.claims.claim;

/**
 * Claim lifecycle:
 * FNOL -> UNDER_REVIEW -> AWAITING_INFO -> UNDER_REVIEW -> APPROVED -> IN_REPAIR -> SETTLED -> CLOSED,
 * or UNDER_REVIEW -> REJECTED -> CLOSED; CLOSED -> REOPENED.
 * Transition rules are not enforced yet (later step).
 */
public enum ClaimStatus {
    FNOL,
    UNDER_REVIEW,
    AWAITING_INFO,
    APPROVED,
    REJECTED,
    IN_REPAIR,
    SETTLED,
    CLOSED,
    REOPENED
}
