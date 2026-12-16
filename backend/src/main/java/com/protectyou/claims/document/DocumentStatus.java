package com.protectyou.claims.document;

/** PENDING_SCAN on upload, then AVAILABLE (scan clean) or REJECTED (scan failed). */
public enum DocumentStatus {
    PENDING_SCAN,
    AVAILABLE,
    REJECTED
}
