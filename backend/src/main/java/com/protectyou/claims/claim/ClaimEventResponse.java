package com.protectyou.claims.claim;

import java.time.Instant;

/** One entry of GET /api/claims/{id}/timeline. fromStatus/toStatus are set only for STATUS_CHANGED. */
public record ClaimEventResponse(Long id,
                                 ClaimEventType eventType,
                                 ClaimStatus fromStatus,
                                 ClaimStatus toStatus,
                                 String details,
                                 String actor,
                                 Instant createdAt) {

    static ClaimEventResponse from(ClaimEvent event) {
        return new ClaimEventResponse(event.getId(), event.getEventType(), event.getFromStatus(),
                event.getToStatus(), event.getDetails(), event.getActor(), event.getCreatedAt());
    }
}
