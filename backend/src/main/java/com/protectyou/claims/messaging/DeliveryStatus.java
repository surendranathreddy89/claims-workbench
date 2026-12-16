package com.protectyou.claims.messaging;

/**
 * OUTBOUND messages: QUEUED, SENT, FAILED. INBOUND messages: always RECEIVED.
 * Mirrors ck_message_direction_status in V1.
 */
public enum DeliveryStatus {
    QUEUED,
    SENT,
    FAILED,
    RECEIVED;

    public boolean isAllowedFor(MessageDirection direction) {
        return direction == MessageDirection.INBOUND
                ? this == RECEIVED
                : this != RECEIVED;
    }
}
