package com.protectyou.claims.common;

/**
 * Line of business. Used for policy.product and claim.type
 * (a claim's type always equals its policy's product).
 */
public enum ProductType {
    MOTOR("MTR"),
    PROPERTY("PRP");

    /** Segment used in the claim number, e.g. CLM-MTR-SG-2026-000001. */
    private final String claimNumberCode;

    ProductType(String claimNumberCode) {
        this.claimNumberCode = claimNumberCode;
    }

    public String claimNumberCode() {
        return claimNumberCode;
    }
}
