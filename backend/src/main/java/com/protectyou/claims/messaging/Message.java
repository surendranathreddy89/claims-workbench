package com.protectyou.claims.messaging;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * A message between adjuster and repairer on a claim.
 * Create with {@link #outbound} or {@link #inbound} so direction and
 * delivery status always agree (same rule as the DB CHECK).
 */
@Entity
@Table(name = "message")
public class Message {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "claim_id", nullable = false, updatable = false)
    private Long claimId;

    @Column(name = "repairer_id", nullable = false, updatable = false)
    private Long repairerId;

    @Enumerated(EnumType.STRING)
    @Column(name = "direction", nullable = false, length = 10, updatable = false)
    private MessageDirection direction;

    @Column(name = "body", nullable = false, length = 4000, updatable = false)
    private String body;

    @Enumerated(EnumType.STRING)
    @Column(name = "delivery_status", nullable = false, length = 20)
    private DeliveryStatus deliveryStatus;

    @Column(name = "retry_count", nullable = false)
    private int retryCount;

    /** Adjuster id for OUTBOUND; null for INBOUND. */
    @Column(name = "sent_by", length = 50, updatable = false)
    private String sentBy;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Message() {
        // for JPA
    }

    private Message(Long claimId, Long repairerId, MessageDirection direction, String body,
                    DeliveryStatus deliveryStatus, String sentBy) {
        this.claimId = claimId;
        this.repairerId = repairerId;
        this.direction = direction;
        this.body = body;
        this.deliveryStatus = deliveryStatus;
        this.retryCount = 0;
        this.sentBy = sentBy;
    }

    /** Adjuster to repairer; starts QUEUED. */
    public static Message outbound(Long claimId, Long repairerId, String body, String sentBy) {
        return new Message(claimId, repairerId, MessageDirection.OUTBOUND, body, DeliveryStatus.QUEUED, sentBy);
    }

    /** Repairer to adjuster; always RECEIVED. */
    public static Message inbound(Long claimId, Long repairerId, String body) {
        return new Message(claimId, repairerId, MessageDirection.INBOUND, body, DeliveryStatus.RECEIVED, null);
    }

    public Long getId() {
        return id;
    }

    public Long getClaimId() {
        return claimId;
    }

    public Long getRepairerId() {
        return repairerId;
    }

    public MessageDirection getDirection() {
        return direction;
    }

    public String getBody() {
        return body;
    }

    public DeliveryStatus getDeliveryStatus() {
        return deliveryStatus;
    }

    /** Rejects combinations the DB CHECK would reject (e.g. INBOUND + SENT). */
    public void setDeliveryStatus(DeliveryStatus deliveryStatus) {
        if (!deliveryStatus.isAllowedFor(direction)) {
            throw new IllegalArgumentException(
                    "Delivery status " + deliveryStatus + " is not allowed for " + direction + " messages");
        }
        this.deliveryStatus = deliveryStatus;
    }

    public int getRetryCount() {
        return retryCount;
    }

    public void incrementRetryCount() {
        this.retryCount++;
    }

    public String getSentBy() {
        return sentBy;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
