package com.protectyou.claims.claim;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.protectyou.claims.common.Market;
import com.protectyou.claims.common.ProductType;
import com.protectyou.claims.party.Party;
import com.protectyou.claims.policy.Policy;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * Claim aggregate root.
 * <p>
 * policy and claimant are LAZY many-to-one: claim details need the policy's limit,
 * excess and currency, and the claimant's contact details. Child tables (reserve,
 * payment, claim_event, document, message) reference the claim by plain id only.
 */
@Entity
@Table(name = "claim")
public class Claim {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "claim_number", nullable = false, length = 22, unique = true, updatable = false)
    private String claimNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "policy_id", nullable = false, updatable = false)
    private Policy policy;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "claimant_id", nullable = false, updatable = false)
    private Party claimant;

    /** Copied from policy.product; kept as a column for filtering. */
    @Enumerated(EnumType.STRING)
    @Column(name = "type", nullable = false, length = 20, updatable = false)
    private ProductType type;

    /** Copied from policy.market; kept as a column for filtering. */
    @Enumerated(EnumType.STRING)
    @Column(name = "market", nullable = false, length = 2, updatable = false)
    private Market market;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ClaimStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "priority", nullable = false, length = 10)
    private ClaimPriority priority;

    @Column(name = "loss_date", nullable = false)
    private LocalDate lossDate;

    @Column(name = "reported_date", nullable = false)
    private LocalDate reportedDate;

    @Column(name = "assigned_adjuster", length = 50)
    private String assignedAdjuster;

    @Column(name = "description", nullable = false, length = 4000)
    private String description;

    @Version
    @Column(name = "version", nullable = false)
    private Long version;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Claim() {
        // for JPA
    }

    /**
     * New claims start in FNOL. type and market are taken from the policy,
     * which matches the composite FK (policy_id, type, market) in the schema.
     */
    public Claim(String claimNumber, Policy policy, Party claimant, ClaimPriority priority,
                 LocalDate lossDate, LocalDate reportedDate, String description) {
        this.claimNumber = claimNumber;
        this.policy = policy;
        this.claimant = claimant;
        this.type = policy.getProduct();
        this.market = policy.getMarket();
        this.status = ClaimStatus.FNOL;
        this.priority = priority;
        this.lossDate = lossDate;
        this.reportedDate = reportedDate;
        this.description = description;
    }

    public Long getId() {
        return id;
    }

    public String getClaimNumber() {
        return claimNumber;
    }

    public Policy getPolicy() {
        return policy;
    }

    public Party getClaimant() {
        return claimant;
    }

    public ProductType getType() {
        return type;
    }

    public Market getMarket() {
        return market;
    }

    public ClaimStatus getStatus() {
        return status;
    }

    /**
     * The only way to change status: the transition is checked against
     * {@link ClaimStatusTransitions} first. On failure nothing changes.
     *
     * @param totalOutstanding current total outstanding reserve (INDEMNITY + EXPENSE)
     * @return the previous status (for the audit event)
     * @throws InvalidStatusTransitionException if the transition is not allowed
     * @throws ReasonRequiredException if the target status needs a reason and none was given
     * @throws OutstandingReserveException if moving to SETTLED/CLOSED while reserve is outstanding
     */
    public ClaimStatus changeStatus(ClaimStatus target, String reason, BigDecimal totalOutstanding) {
        ClaimStatusTransitions.check(this.status, target, reason, totalOutstanding, market.currency());
        ClaimStatus previous = this.status;
        this.status = target;
        return previous;
    }

    public ClaimPriority getPriority() {
        return priority;
    }

    public void setPriority(ClaimPriority priority) {
        this.priority = priority;
    }

    public LocalDate getLossDate() {
        return lossDate;
    }

    public LocalDate getReportedDate() {
        return reportedDate;
    }

    public String getAssignedAdjuster() {
        return assignedAdjuster;
    }

    public void setAssignedAdjuster(String assignedAdjuster) {
        this.assignedAdjuster = assignedAdjuster;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Long getVersion() {
        return version;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
