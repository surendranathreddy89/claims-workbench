-- =====================================================================
-- V1: core schema for the claims workbench (MySQL 8, InnoDB, utf8mb4)
--
-- Conventions
--   * Money: DECIMAL(19,2). Currency: ISO-4217 code, must match the market.
--   * Dates: DATE for business dates, DATETIME(6) for instants (stored in UTC).
--   * Enum-like columns are VARCHAR + CHECK (not MySQL ENUM), so they map to
--     Java enums with @Enumerated(EnumType.STRING).
--   * Markets: SG, HK, MY, TH, ID, PH  ->  SGD, HKD, MYR, THB, IDR, PHP.
-- =====================================================================

-- ---------------------------------------------------------------------
-- policy
-- ---------------------------------------------------------------------
CREATE TABLE policy (
    id             BIGINT         NOT NULL AUTO_INCREMENT,
    policy_number  VARCHAR(30)    NOT NULL,
    product        VARCHAR(20)    NOT NULL,
    market         VARCHAR(2)     NOT NULL,
    coverage_limit DECIMAL(19, 2) NOT NULL,
    excess         DECIMAL(19, 2) NOT NULL,
    currency       VARCHAR(3)     NOT NULL,
    created_at     DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at     DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_policy_number (policy_number),
    -- Target of claim's composite FK: a claim's type/market must equal its policy's product/market.
    UNIQUE KEY uk_policy_id_product_market (id, product, market),
    KEY idx_policy_market_product (market, product),
    CONSTRAINT ck_policy_product CHECK (product IN ('MOTOR', 'PROPERTY')),
    CONSTRAINT ck_policy_market CHECK (market IN ('SG', 'HK', 'MY', 'TH', 'ID', 'PH')),
    CONSTRAINT ck_policy_currency_matches_market CHECK (
        (market = 'SG' AND currency = 'SGD') OR
        (market = 'HK' AND currency = 'HKD') OR
        (market = 'MY' AND currency = 'MYR') OR
        (market = 'TH' AND currency = 'THB') OR
        (market = 'ID' AND currency = 'IDR') OR
        (market = 'PH' AND currency = 'PHP')
    ),
    CONSTRAINT ck_policy_amounts CHECK (coverage_limit > 0 AND excess >= 0 AND excess < coverage_limit)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- party: claimants and repairers
-- ---------------------------------------------------------------------
CREATE TABLE party (
    id         BIGINT       NOT NULL AUTO_INCREMENT,
    type       VARCHAR(20)  NOT NULL,
    name       VARCHAR(200) NOT NULL,
    email      VARCHAR(254) NULL,
    phone      VARCHAR(30)  NULL,
    created_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_party_type_name (type, name),
    CONSTRAINT ck_party_type CHECK (type IN ('CLAIMANT', 'REPAIRER'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- claim
-- claim_number = CLM-<MTR|PRP>-<market>-<yyyy>-<nnnnnn>, e.g. CLM-MTR-SG-2026-000001.
-- type and market are real columns; always filter on them, never parse the number.
-- Status flow:
--   FNOL -> UNDER_REVIEW -> AWAITING_INFO -> UNDER_REVIEW -> APPROVED -> IN_REPAIR -> SETTLED -> CLOSED
--   UNDER_REVIEW -> REJECTED -> CLOSED;  CLOSED -> REOPENED
-- ---------------------------------------------------------------------
CREATE TABLE claim (
    id                BIGINT        NOT NULL AUTO_INCREMENT,
    claim_number      VARCHAR(22)   NOT NULL,
    policy_id         BIGINT        NOT NULL,
    claimant_id       BIGINT        NOT NULL,
    type              VARCHAR(20)   NOT NULL,
    market            VARCHAR(2)    NOT NULL,
    status            VARCHAR(20)   NOT NULL,
    priority          VARCHAR(10)   NOT NULL,
    loss_date         DATE          NOT NULL,
    reported_date     DATE          NOT NULL,
    assigned_adjuster VARCHAR(50)   NULL,
    description       VARCHAR(4000) NOT NULL,
    version           BIGINT        NOT NULL DEFAULT 0,
    created_at        DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at        DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_claim_number (claim_number),
    -- Adjuster's work queue: "my claims", filtered by status, sorted by reported date.
    KEY idx_claim_adjuster_status_reported (assigned_adjuster, status, reported_date),
    KEY idx_claim_status_reported (status, reported_date),
    KEY idx_claim_market_type (market, type),
    KEY idx_claim_priority (priority),
    KEY idx_claim_reported_date (reported_date),
    KEY idx_claim_policy (policy_id, type, market),
    KEY idx_claim_claimant (claimant_id),
    CONSTRAINT fk_claim_policy FOREIGN KEY (policy_id, type, market)
        REFERENCES policy (id, product, market),
    CONSTRAINT fk_claim_claimant FOREIGN KEY (claimant_id) REFERENCES party (id),
    CONSTRAINT ck_claim_type CHECK (type IN ('MOTOR', 'PROPERTY')),
    CONSTRAINT ck_claim_market CHECK (market IN ('SG', 'HK', 'MY', 'TH', 'ID', 'PH')),
    CONSTRAINT ck_claim_status CHECK (status IN (
        'FNOL', 'UNDER_REVIEW', 'AWAITING_INFO', 'APPROVED', 'REJECTED',
        'IN_REPAIR', 'SETTLED', 'CLOSED', 'REOPENED'
    )),
    CONSTRAINT ck_claim_priority CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    CONSTRAINT ck_claim_dates CHECK (loss_date <= reported_date),
    CONSTRAINT ck_claim_number_format CHECK (
        REGEXP_LIKE(claim_number, '^CLM-(MTR|PRP)-(SG|HK|MY|TH|ID|PH)-[0-9]{4}-[0-9]{6}$', 'c')
    ),
    -- The number's type/market segment must agree with the type/market columns.
    CONSTRAINT ck_claim_number_matches_columns CHECK (
        LEFT(claim_number, 10) = CONCAT('CLM-', IF(type = 'MOTOR', 'MTR', 'PRP'), '-', market)
    )
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- claim_number_sequence: running number per (type, market, year).
-- A new year gets a new row, so numbering restarts at 000001 every year.
-- Allocate atomically (row lock held until commit), e.g.:
--   INSERT INTO claim_number_sequence (claim_type, market, claim_year, last_number)
--   VALUES (?, ?, ?, LAST_INSERT_ID(1))
--   ON DUPLICATE KEY UPDATE last_number = LAST_INSERT_ID(last_number + 1);
--   SELECT LAST_INSERT_ID();
-- ---------------------------------------------------------------------
CREATE TABLE claim_number_sequence (
    claim_type  VARCHAR(20) NOT NULL,
    market      VARCHAR(2)  NOT NULL,
    claim_year  INT         NOT NULL,
    last_number INT         NOT NULL,
    PRIMARY KEY (claim_type, market, claim_year),
    CONSTRAINT ck_seq_type CHECK (claim_type IN ('MOTOR', 'PROPERTY')),
    CONSTRAINT ck_seq_market CHECK (market IN ('SG', 'HK', 'MY', 'TH', 'ID', 'PH')),
    CONSTRAINT ck_seq_year CHECK (claim_year BETWEEN 2000 AND 9999),
    -- 6-digit running number: at most 999999 claims per type/market/year.
    CONSTRAINT ck_seq_last_number CHECK (last_number BETWEEN 0 AND 999999)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- reserve: reserve history, one row per change (rows are never updated).
-- amount is the NEW outstanding reserve for that category after the change;
-- the current reserve is the latest row per (claim_id, category).
-- ---------------------------------------------------------------------
CREATE TABLE reserve (
    id         BIGINT         NOT NULL AUTO_INCREMENT,
    claim_id   BIGINT         NOT NULL,
    category   VARCHAR(20)    NOT NULL,
    amount     DECIMAL(19, 2) NOT NULL,
    currency   VARCHAR(3)     NOT NULL,
    reason     VARCHAR(500)   NOT NULL,
    created_by VARCHAR(50)    NOT NULL,
    created_at DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_reserve_claim_category_created (claim_id, category, created_at),
    CONSTRAINT fk_reserve_claim FOREIGN KEY (claim_id) REFERENCES claim (id),
    CONSTRAINT ck_reserve_category CHECK (category IN ('INDEMNITY', 'EXPENSE')),
    CONSTRAINT ck_reserve_amount CHECK (amount >= 0),
    CONSTRAINT ck_reserve_currency CHECK (currency IN ('SGD', 'HKD', 'MYR', 'THB', 'IDR', 'PHP'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- payment
-- ---------------------------------------------------------------------
CREATE TABLE payment (
    id         BIGINT         NOT NULL AUTO_INCREMENT,
    claim_id   BIGINT         NOT NULL,
    amount     DECIMAL(19, 2) NOT NULL,
    currency   VARCHAR(3)     NOT NULL,
    paid_date  DATE           NOT NULL,
    created_at DATETIME(6)    NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_payment_claim_paid (claim_id, paid_date),
    CONSTRAINT fk_payment_claim FOREIGN KEY (claim_id) REFERENCES claim (id),
    CONSTRAINT ck_payment_amount CHECK (amount > 0),
    CONSTRAINT ck_payment_currency CHECK (currency IN ('SGD', 'HKD', 'MYR', 'THB', 'IDR', 'PHP'))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- claim_event: audit trail. Append-only: the application only INSERTs and
-- SELECTs (no update/delete in repository or service). In production the app's
-- DB user would be granted only INSERT, SELECT on this table.
-- ---------------------------------------------------------------------
CREATE TABLE claim_event (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    claim_id    BIGINT        NOT NULL,
    event_type  VARCHAR(30)   NOT NULL,
    from_status VARCHAR(20)   NULL,
    to_status   VARCHAR(20)   NULL,
    details     VARCHAR(2000) NULL,
    actor       VARCHAR(50)   NOT NULL,
    created_at  DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_claim_event_claim_created (claim_id, created_at),
    KEY idx_claim_event_type_created (event_type, created_at),
    CONSTRAINT fk_claim_event_claim FOREIGN KEY (claim_id) REFERENCES claim (id),
    CONSTRAINT ck_claim_event_type CHECK (event_type IN (
        'CLAIM_CREATED', 'ADJUSTER_ASSIGNED', 'STATUS_CHANGED', 'RESERVE_ADJUSTED',
        'PAYMENT_RECORDED', 'DOCUMENT_UPLOADED', 'MESSAGE_SENT', 'MESSAGE_RECEIVED'
    )),
    CONSTRAINT ck_claim_event_from_status CHECK (from_status IS NULL OR from_status IN (
        'FNOL', 'UNDER_REVIEW', 'AWAITING_INFO', 'APPROVED', 'REJECTED',
        'IN_REPAIR', 'SETTLED', 'CLOSED', 'REOPENED'
    )),
    CONSTRAINT ck_claim_event_to_status CHECK (to_status IS NULL OR to_status IN (
        'FNOL', 'UNDER_REVIEW', 'AWAITING_INFO', 'APPROVED', 'REJECTED',
        'IN_REPAIR', 'SETTLED', 'CLOSED', 'REOPENED'
    )),
    CONSTRAINT ck_claim_event_status_change CHECK (
        event_type <> 'STATUS_CHANGED'
        OR (from_status IS NOT NULL AND to_status IS NOT NULL AND from_status <> to_status)
    )
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- document: metadata only; file bytes live in storage at storage_path.
-- Status: PENDING_SCAN on upload -> AVAILABLE (scan clean) or REJECTED (scan failed).
-- ---------------------------------------------------------------------
CREATE TABLE document (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    claim_id     BIGINT       NOT NULL,
    file_name    VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    size_bytes   BIGINT       NOT NULL,
    storage_path VARCHAR(500) NOT NULL,
    status       VARCHAR(20)  NOT NULL,
    uploaded_by  VARCHAR(50)  NOT NULL,
    uploaded_at  DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at   DATETIME(6)  NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    UNIQUE KEY uk_document_storage_path (storage_path),
    KEY idx_document_claim_uploaded (claim_id, uploaded_at),
    KEY idx_document_status (status),
    CONSTRAINT fk_document_claim FOREIGN KEY (claim_id) REFERENCES claim (id),
    CONSTRAINT ck_document_status CHECK (status IN ('PENDING_SCAN', 'AVAILABLE', 'REJECTED')),
    CONSTRAINT ck_document_size CHECK (size_bytes >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;

-- ---------------------------------------------------------------------
-- message: adjuster <-> repairer messages on a claim.
-- ---------------------------------------------------------------------
CREATE TABLE message (
    id              BIGINT        NOT NULL AUTO_INCREMENT,
    claim_id        BIGINT        NOT NULL,
    repairer_id     BIGINT        NOT NULL,
    direction       VARCHAR(10)   NOT NULL,
    body            VARCHAR(4000) NOT NULL,
    delivery_status VARCHAR(20)   NOT NULL,
    retry_count     INT           NOT NULL DEFAULT 0,
    sent_by         VARCHAR(50)   NULL,
    created_at      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    updated_at      DATETIME(6)   NOT NULL DEFAULT CURRENT_TIMESTAMP(6) ON UPDATE CURRENT_TIMESTAMP(6),
    PRIMARY KEY (id),
    KEY idx_message_claim_created (claim_id, created_at),
    KEY idx_message_repairer (repairer_id),
    KEY idx_message_delivery_status (delivery_status),
    CONSTRAINT fk_message_claim FOREIGN KEY (claim_id) REFERENCES claim (id),
    CONSTRAINT fk_message_repairer FOREIGN KEY (repairer_id) REFERENCES party (id),
    CONSTRAINT ck_message_direction CHECK (direction IN ('OUTBOUND', 'INBOUND')),
    CONSTRAINT ck_message_delivery_status CHECK (delivery_status IN ('QUEUED', 'SENT', 'FAILED', 'RECEIVED')),
    -- OUTBOUND: QUEUED / SENT / FAILED.  INBOUND: always RECEIVED.
    CONSTRAINT ck_message_direction_status CHECK (
        (direction = 'OUTBOUND' AND delivery_status IN ('QUEUED', 'SENT', 'FAILED'))
        OR (direction = 'INBOUND' AND delivery_status = 'RECEIVED')
    ),
    CONSTRAINT ck_message_retry_count CHECK (retry_count >= 0)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci;
