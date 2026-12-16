package com.protectyou.claims.claim;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/claims/{id}/transitions.
 * version = the claim version the client last read (from GET /api/claims/{id}).
 * reason is required for REJECTED, REOPENED and AWAITING_INFO; max 2000 chars (claim_event.details).
 */
public record ClaimTransitionRequest(
        @NotNull(message = "targetStatus is required")
        ClaimStatus targetStatus,

        @Size(max = 2000, message = "reason must be at most 2000 characters")
        String reason,

        @NotNull(message = "version is required")
        Long version) {
}
