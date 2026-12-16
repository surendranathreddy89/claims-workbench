-- =====================================================================
-- V3: payment.category (INDEMNITY | EXPENSE), so paid and incurred can be
-- split by reserve category.
-- =====================================================================

-- Existing rows get INDEMNITY through the temporary default. All 9 V2 payments
-- are repair / settlement payments, so none of them needs to be re-classified.
ALTER TABLE payment
    ADD COLUMN category VARCHAR(20) NOT NULL DEFAULT 'INDEMNITY' AFTER claim_id,
    ADD CONSTRAINT ck_payment_category CHECK (category IN ('INDEMNITY', 'EXPENSE'));

-- No default from now on: the application must always say which category it pays.
ALTER TABLE payment ALTER COLUMN category DROP DEFAULT;

-- ---------------------------------------------------------------------
-- Sample EXPENSE payments (fees), each paid against an EXPENSE reserve.
-- As in V2, every payment is followed by a reserve row with the new
-- outstanding amount, plus matching claim_event rows.
--   Claim  2 (SG): assessor fee paid in full        -> EXPENSE reserve 450.00 -> 0.00
--   Claim 21 (TH): loss adjuster interim invoice    -> EXPENSE reserve 60,000.00 -> 25,000.00
--   Claim 24 (ID): legal opinion on the exclusion   -> new EXPENSE reserve 5,000,000.00, then 0.00
-- ---------------------------------------------------------------------
INSERT INTO reserve (claim_id, category, amount, currency, reason, created_by, created_at) VALUES
    ( 2, 'EXPENSE',       0.00, 'SGD', 'Assessor fee paid',                     'adj-001', '2026-11-10 16:00:00'),
    (21, 'EXPENSE',   25000.00, 'THB', 'Loss adjuster interim invoice paid',    'adj-003', '2026-11-22 16:00:00'),
    (24, 'EXPENSE', 5000000.00, 'IDR', 'Legal opinion on policy exclusion',     'adj-002', '2026-11-05 10:00:00'),
    (24, 'EXPENSE',       0.00, 'IDR', 'Legal fee paid',                        'adj-002', '2026-11-20 16:00:00');

INSERT INTO payment (claim_id, category, amount, currency, paid_date, created_at) VALUES
    ( 2, 'EXPENSE',     450.00, 'SGD', '2026-11-10', '2026-11-10 15:30:00'),
    (21, 'EXPENSE',   35000.00, 'THB', '2026-11-22', '2026-11-22 15:30:00'),
    (24, 'EXPENSE', 5000000.00, 'IDR', '2026-11-20', '2026-11-20 15:30:00');

INSERT INTO claim_event (claim_id, event_type, details, actor, created_at) VALUES
    ( 2, 'PAYMENT_RECORDED', 'EXPENSE payment of SGD 450.00 on 2026-11-10 (assessor fee)',             'adj-001', '2026-11-10 15:30:00'),
    ( 2, 'RESERVE_ADJUSTED', 'EXPENSE reserve set to SGD 0.00 - Assessor fee paid',                     'adj-001', '2026-11-10 16:00:00'),
    (21, 'PAYMENT_RECORDED', 'EXPENSE payment of THB 35,000.00 on 2026-11-22 (loss adjuster)',          'adj-003', '2026-11-22 15:30:00'),
    (21, 'RESERVE_ADJUSTED', 'EXPENSE reserve set to THB 25,000.00 - Loss adjuster interim invoice paid', 'adj-003', '2026-11-22 16:00:00'),
    (24, 'RESERVE_ADJUSTED', 'EXPENSE reserve set to IDR 5,000,000.00 - Legal opinion on policy exclusion', 'adj-002', '2026-11-05 10:00:00'),
    (24, 'PAYMENT_RECORDED', 'EXPENSE payment of IDR 5,000,000.00 on 2026-11-20 (legal fee)',           'adj-002', '2026-11-20 15:30:00'),
    (24, 'RESERVE_ADJUSTED', 'EXPENSE reserve set to IDR 0.00 - Legal fee paid',                        'adj-002', '2026-11-20 16:00:00');
