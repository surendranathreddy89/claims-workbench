package com.protectyou.claims.claim;

import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.Immutable;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * Audit trail entry. Append-only: {@code @Immutable}, no setters,
 * and {@link ClaimEventRepository} exposes only insert and read.
 */
@Entity
@Immutable
@Table(name = "claim_event")
public class ClaimEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "claim_id", nullable = false)
    private Long claimId;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false, length = 30)
    private ClaimEventType eventType;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 20)
    private ClaimStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", length = 20)
    private ClaimStatus toStatus;

    @Column(name = "details", length = 2000)
    private String details;

    @Column(name = "actor", nullable = false, length = 50)
    private String actor;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ClaimEvent() {
        // for JPA
    }

    public ClaimEvent(Long claimId, ClaimEventType eventType, ClaimStatus fromStatus,
                      ClaimStatus toStatus, String details, String actor) {
        this.claimId = claimId;
        this.eventType = eventType;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.details = details;
        this.actor = actor;
    }

    /** Event without a status change (reserve, payment, document, message, ...). */
    public static ClaimEvent of(Long claimId, ClaimEventType eventType, String details, String actor) {
        return new ClaimEvent(claimId, eventType, null, null, details, actor);
    }

    public static ClaimEvent statusChanged(Long claimId, ClaimStatus from, ClaimStatus to,
                                           String details, String actor) {
        return new ClaimEvent(claimId, ClaimEventType.STATUS_CHANGED, from, to, details, actor);
    }

    public Long getId() {
        return id;
    }

    public Long getClaimId() {
        return claimId;
    }

    public ClaimEventType getEventType() {
        return eventType;
    }

    public ClaimStatus getFromStatus() {
        return fromStatus;
    }

    public ClaimStatus getToStatus() {
        return toStatus;
    }

    public String getDetails() {
        return details;
    }

    public String getActor() {
        return actor;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
