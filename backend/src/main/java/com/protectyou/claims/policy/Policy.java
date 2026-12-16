package com.protectyou.claims.policy;

import java.math.BigDecimal;
import java.time.Instant;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.protectyou.claims.common.CurrencyCode;
import com.protectyou.claims.common.Market;
import com.protectyou.claims.common.ProductType;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "policy")
public class Policy {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "policy_number", nullable = false, length = 30, unique = true)
    private String policyNumber;

    @Enumerated(EnumType.STRING)
    @Column(name = "product", nullable = false, length = 20)
    private ProductType product;

    @Enumerated(EnumType.STRING)
    @Column(name = "market", nullable = false, length = 2)
    private Market market;

    @Column(name = "coverage_limit", nullable = false, precision = 19, scale = 2)
    private BigDecimal coverageLimit;

    @Column(name = "excess", nullable = false, precision = 19, scale = 2)
    private BigDecimal excess;

    @Enumerated(EnumType.STRING)
    @Column(name = "currency", nullable = false, length = 3)
    private CurrencyCode currency;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Policy() {
        // for JPA
    }

    /** Currency is derived from the market, so they can never disagree. */
    public Policy(String policyNumber, ProductType product, Market market,
                  BigDecimal coverageLimit, BigDecimal excess) {
        this.policyNumber = policyNumber;
        this.product = product;
        this.market = market;
        this.coverageLimit = coverageLimit;
        this.excess = excess;
        this.currency = market.currency();
    }

    public Long getId() {
        return id;
    }

    public String getPolicyNumber() {
        return policyNumber;
    }

    public ProductType getProduct() {
        return product;
    }

    public Market getMarket() {
        return market;
    }

    public BigDecimal getCoverageLimit() {
        return coverageLimit;
    }

    public BigDecimal getExcess() {
        return excess;
    }

    public CurrencyCode getCurrency() {
        return currency;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
