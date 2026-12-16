-- =====================================================================
-- V2: sample data for local development and demo.
--   16 policies, 16 claimants, 9 repairers, 30 claims across 6 markets,
--   reserve history, payments, and a matching claim_event audit trail.
--   Adjusters: adj-001, adj-002, adj-003 (2 FNOL claims unassigned).
--   Dates are fixed; "today" when written was 2026-12-16.
--   All names, emails and phone numbers are fictitious.
-- =====================================================================

-- ---------------------------------------------------------------------
-- Policies (currency always matches market)
-- ---------------------------------------------------------------------
INSERT INTO policy (id, policy_number, product, market, coverage_limit, excess, currency) VALUES
    ( 1, 'POL-SG-MTR-100101', 'MOTOR',    'SG',      85000.00,     1000.00, 'SGD'),
    ( 2, 'POL-SG-MTR-100102', 'MOTOR',    'SG',     120000.00,     1500.00, 'SGD'),
    ( 3, 'POL-SG-PRP-200101', 'PROPERTY', 'SG',     750000.00,     2500.00, 'SGD'),
    ( 4, 'POL-HK-MTR-100201', 'MOTOR',    'HK',     450000.00,     5000.00, 'HKD'),
    ( 5, 'POL-HK-PRP-200201', 'PROPERTY', 'HK',    4500000.00,    10000.00, 'HKD'),
    ( 6, 'POL-HK-PRP-200202', 'PROPERTY', 'HK',    2800000.00,     8000.00, 'HKD'),
    ( 7, 'POL-MY-MTR-100301', 'MOTOR',    'MY',     150000.00,     1000.00, 'MYR'),
    ( 8, 'POL-MY-MTR-100302', 'MOTOR',    'MY',      95000.00,      500.00, 'MYR'),
    ( 9, 'POL-MY-PRP-200301', 'PROPERTY', 'MY',     900000.00,     2000.00, 'MYR'),
    (10, 'POL-TH-MTR-100401', 'MOTOR',    'TH',    1200000.00,     5000.00, 'THB'),
    (11, 'POL-TH-PRP-200401', 'PROPERTY', 'TH',    6000000.00,    20000.00, 'THB'),
    (12, 'POL-ID-MTR-100501', 'MOTOR',    'ID',  450000000.00,   500000.00, 'IDR'),
    (13, 'POL-ID-MTR-100502', 'MOTOR',    'ID',  280000000.00,   300000.00, 'IDR'),
    (14, 'POL-ID-PRP-200501', 'PROPERTY', 'ID', 3500000000.00, 10000000.00, 'IDR'),
    (15, 'POL-PH-MTR-100601', 'MOTOR',    'PH',    1500000.00,    10000.00, 'PHP'),
    (16, 'POL-PH-PRP-200601', 'PROPERTY', 'PH',    9000000.00,    25000.00, 'PHP');

-- ---------------------------------------------------------------------
-- Parties: claimants (1-16) and repairers (17-25)
-- ---------------------------------------------------------------------
INSERT INTO party (id, type, name, email, phone) VALUES
    ( 1, 'CLAIMANT', 'Tan Wei Ming',            'tan.weiming@example.com',     '+65 9123 4567'),
    ( 2, 'CLAIMANT', 'Priya Nair',              'priya.nair@example.com',      '+65 8234 5678'),
    ( 3, 'CLAIMANT', 'Chan Ka Yan',             'chan.kayan@example.com',      '+852 9123 4567'),
    ( 4, 'CLAIMANT', 'Wong Siu Fung',           'wong.siufung@example.com',    '+852 6234 5678'),
    ( 5, 'CLAIMANT', 'Ahmad Faizal bin Rahman', 'ahmad.faizal@example.com',    '+60 12-345 6789'),
    ( 6, 'CLAIMANT', 'Lim Mei Ling',            'lim.meiling@example.com',     '+60 16-234 5678'),
    ( 7, 'CLAIMANT', 'Somchai Prasert',         'somchai.p@example.com',       '+66 81 234 5678'),
    ( 8, 'CLAIMANT', 'Nattaya Wongsa',          'nattaya.w@example.com',       '+66 89 876 5432'),
    ( 9, 'CLAIMANT', 'Budi Santoso',            'budi.santoso@example.com',    '+62 812 3456 7890'),
    (10, 'CLAIMANT', 'Siti Rahmawati',          'siti.rahmawati@example.com',  '+62 813 9876 5432'),
    (11, 'CLAIMANT', 'Maria Santos',            'maria.santos@example.com',    '+63 917 123 4567'),
    (12, 'CLAIMANT', 'Jose Reyes',              'jose.reyes@example.com',      '+63 918 765 4321'),
    (13, 'CLAIMANT', 'Lee Jun Hao',             'lee.junhao@example.com',      '+65 9345 6789'),
    (14, 'CLAIMANT', 'Cheung Pak Lam',          'cheung.paklam@example.com',   '+852 5345 6789'),
    (15, 'CLAIMANT', 'Kumar Selvam',            'kumar.selvam@example.com',    '+60 19-876 5432'),
    (16, 'CLAIMANT', 'Dewi Lestari',            'dewi.lestari@example.com',    '+62 811 2233 4455'),
    (17, 'REPAIRER', 'Merlion Auto Works (SG)',             'workshop@merlion-auto.example.com',  '+65 6123 4567'),
    (18, 'REPAIRER', 'Straits Home Restoration (SG)',       'jobs@straits-restore.example.com',   '+65 6234 5678'),
    (19, 'REPAIRER', 'Kowloon Panel & Paint (HK)',          'service@kln-panel.example.com',      '+852 2345 6789'),
    (20, 'REPAIRER', 'Harbour Building Services (HK)',      'claims@harbour-bs.example.com',      '+852 2456 7890'),
    (21, 'REPAIRER', 'Klang Valley Auto Body (MY)',         'service@kv-autobody.example.com',    '+60 3-2345 6789'),
    (22, 'REPAIRER', 'Chao Phraya Collision Centre (TH)',   'service@cp-collision.example.com',   '+66 2 234 5678'),
    (23, 'REPAIRER', 'Siam Property Restoration (TH)',      'jobs@siam-restore.example.com',      '+66 2 345 6789'),
    (24, 'REPAIRER', 'Bengkel Nusantara Jaya (ID)',         'servis@nusantara-jaya.example.com',  '+62 21 2345 6789'),
    (25, 'REPAIRER', 'Luzon Auto Repair Center (PH)',       'service@luzon-auto.example.com',     '+63 2 8234 5678');

-- ---------------------------------------------------------------------
-- Claims
--   Status:   FNOL 6, UNDER_REVIEW 5, AWAITING_INFO 5, APPROVED 3, IN_REPAIR 3,
--             SETTLED 2, CLOSED 3, REJECTED 1, REOPENED 2
--   Priority: URGENT 3, HIGH 8, MEDIUM 11, LOW 8
--   Type:     MOTOR 17, PROPERTY 13
--   17 claims reported before 2026-11-16 (older than 30 days), 13 within the last 30 days.
-- ---------------------------------------------------------------------
INSERT INTO claim (id, claim_number, policy_id, claimant_id, type, market, status, priority,
                   loss_date, reported_date, assigned_adjuster, description) VALUES
    -- Singapore
    ( 1, 'CLM-MTR-SG-2026-000001',  1,  1, 'MOTOR',    'SG', 'CLOSED',        'LOW',    '2026-08-28', '2026-08-29', 'adj-001',
        'Rear-end collision at traffic light on PIE. Rear bumper and tail lamp replaced.'),
    ( 2, 'CLM-MTR-SG-2026-000002',  2, 13, 'MOTOR',    'SG', 'IN_REPAIR',     'MEDIUM', '2026-10-20', '2026-10-21', 'adj-001',
        'Side-swiped while changing lanes on CTE. Left doors and wing mirror damaged; third party admitted liability.'),
    ( 3, 'CLM-PRP-SG-2026-000001',  3,  2, 'PROPERTY', 'SG', 'UNDER_REVIEW',  'HIGH',   '2026-11-02', '2026-11-03', 'adj-002',
        'Water leak from upstairs unit damaged kitchen ceiling, cabinets and flooring.'),
    ( 4, 'CLM-MTR-SG-2026-000003',  1,  1, 'MOTOR',    'SG', 'AWAITING_INFO', 'MEDIUM', '2026-11-25', '2026-11-26', 'adj-001',
        'Windscreen cracked by debris from a lorry on AYE. Awaiting workshop quotation.'),
    ( 5, 'CLM-MTR-SG-2026-000004',  2, 13, 'MOTOR',    'SG', 'FNOL',          'URGENT', '2026-12-14', '2026-12-15', NULL,
        'Multi-vehicle collision on ECP. Vehicle not drivable; driver taken to hospital with minor injuries.'),
    ( 6, 'CLM-PRP-SG-2026-000002',  3,  2, 'PROPERTY', 'SG', 'FNOL',          'LOW',    '2026-12-10', '2026-12-12', 'adj-002',
        'Burglary at residence. Laptop and jewellery reported stolen; police report filed.'),
    -- Hong Kong
    ( 7, 'CLM-PRP-HK-2025-000014',  5,  3, 'PROPERTY', 'HK', 'AWAITING_INFO', 'HIGH',   '2025-12-08', '2025-12-09', 'adj-003',
        'Kitchen fire in ground-floor restaurant spread to dining area. Awaiting final loss adjuster report.'),
    ( 8, 'CLM-MTR-HK-2026-000001',  4,  4, 'MOTOR',    'HK', 'REOPENED',      'MEDIUM', '2026-09-05', '2026-09-06', 'adj-003',
        'Collision with taxi at Nathan Road junction. Front bumper and bonnet repaired; reopened after radiator leak found.'),
    ( 9, 'CLM-PRP-HK-2026-000001',  6, 14, 'PROPERTY', 'HK', 'CLOSED',        'LOW',    '2026-09-20', '2026-10-02', 'adj-002',
        'Gradual water seepage in bathroom wall. Declined: wear and tear is excluded.'),
    (10, 'CLM-PRP-HK-2026-000002',  6, 14, 'PROPERTY', 'HK', 'IN_REPAIR',     'MEDIUM', '2026-11-10', '2026-11-11', 'adj-002',
        'Burst water pipe flooded the flat. Flooring and furniture damaged.'),
    (11, 'CLM-PRP-HK-2026-000003',  5,  3, 'PROPERTY', 'HK', 'UNDER_REVIEW',  'URGENT', '2026-11-28', '2026-11-28', 'adj-003',
        'Black rainstorm: shopfront glass shattered and stock water-damaged.'),
    (12, 'CLM-MTR-HK-2026-000002',  4,  4, 'MOTOR',    'HK', 'FNOL',          'MEDIUM', '2026-12-11', '2026-12-12', 'adj-003',
        'Vehicle scratched and wing mirror broken while parked in a Mong Kok car park.'),
    -- Malaysia
    (13, 'CLM-MTR-MY-2026-000001',  7,  5, 'MOTOR',    'MY', 'CLOSED',        'LOW',    '2026-08-15', '2026-08-17', 'adj-001',
        'Hit by a motorcycle on Jalan Ampang. Rear door dented.'),
    (14, 'CLM-MTR-MY-2026-000002',  8,  6, 'MOTOR',    'MY', 'APPROVED',      'HIGH',   '2026-10-30', '2026-11-01', 'adj-001',
        'Vehicle submerged during flash flood in Shah Alam. Engine replacement approved.'),
    (15, 'CLM-MTR-MY-2026-000003',  8,  6, 'MOTOR',    'MY', 'APPROVED',      'LOW',    '2026-11-22', '2026-11-23', 'adj-001',
        'Windscreen shattered by a stone chip on the North-South Expressway.'),
    (16, 'CLM-MTR-MY-2026-000004',  7,  5, 'MOTOR',    'MY', 'FNOL',          'MEDIUM', '2026-12-13', '2026-12-14', NULL,
        'Rear-ended on NKVE during heavy traffic. Boot lid and rear bumper damaged.'),
    (17, 'CLM-PRP-MY-2026-000001',  9, 15, 'PROPERTY', 'MY', 'AWAITING_INFO', 'MEDIUM', '2026-11-18', '2026-11-20', 'adj-002',
        'Roof damaged by fallen tree during thunderstorm; rainwater entered living room.'),
    (18, 'CLM-PRP-MY-2026-000002',  9, 15, 'PROPERTY', 'MY', 'UNDER_REVIEW',  'MEDIUM', '2026-12-05', '2026-12-06', 'adj-002',
        'Burglary at terrace house in Petaling Jaya. Electronics stolen, back door forced open.'),
    -- Thailand
    (19, 'CLM-MTR-TH-2026-000001', 10,  7, 'MOTOR',    'TH', 'SETTLED',       'MEDIUM', '2026-09-12', '2026-09-13', 'adj-003',
        'Collision with pickup truck on Sukhumvit Road. Front-end damage; recovery from third-party insurer pending.'),
    (20, 'CLM-MTR-TH-2026-000002', 10,  7, 'MOTOR',    'TH', 'AWAITING_INFO', 'LOW',    '2026-12-01', '2026-12-02', 'adj-003',
        'Scraped against a pillar in condominium car park. Awaiting repair quotation.'),
    (21, 'CLM-PRP-TH-2026-000001', 11,  8, 'PROPERTY', 'TH', 'IN_REPAIR',     'HIGH',   '2026-10-08', '2026-10-10', 'adj-003',
        'Flooding at Ayutthaya warehouse. Inventory and machinery damaged; restoration in progress.'),
    (22, 'CLM-PRP-TH-2026-000002', 11,  8, 'PROPERTY', 'TH', 'FNOL',          'HIGH',   '2026-12-09', '2026-12-10', 'adj-003',
        'Electrical fire on shophouse ground floor; smoke damage to upper floors.'),
    -- Indonesia
    (23, 'CLM-MTR-ID-2026-000001', 12,  9, 'MOTOR',    'ID', 'REOPENED',      'LOW',    '2026-08-03', '2026-08-05', 'adj-002',
        'Collision with motorcycle in South Jakarta. Reopened: replacement headlamp faulty.'),
    (24, 'CLM-MTR-ID-2026-000002', 13, 16, 'MOTOR',    'ID', 'REJECTED',      'MEDIUM', '2026-10-14', '2026-10-28', 'adj-002',
        'Vehicle damaged while driven by an unlicensed driver. Declined under policy exclusion.'),
    (25, 'CLM-MTR-ID-2026-000003', 12,  9, 'MOTOR',    'ID', 'UNDER_REVIEW',  'HIGH',   '2026-12-03', '2026-12-04', 'adj-002',
        'Vehicle stolen from a mall car park in Surabaya. Police report filed.'),
    (26, 'CLM-PRP-ID-2026-000001', 14, 10, 'PROPERTY', 'ID', 'UNDER_REVIEW',  'HIGH',   '2026-11-05', '2026-11-06', 'adj-002',
        'Earthquake in West Java cracked walls and collapsed the boundary wall.'),
    -- Philippines
    (27, 'CLM-MTR-PH-2026-000001', 15, 11, 'MOTOR',    'PH', 'APPROVED',      'HIGH',   '2026-10-18', '2026-10-19', 'adj-001',
        'Collision with a bus on EDSA. Vehicle declared a total loss.'),
    (28, 'CLM-MTR-PH-2026-000002', 15, 11, 'MOTOR',    'PH', 'FNOL',          'LOW',    '2026-12-15', '2026-12-15', 'adj-001',
        'Side mirror broken by a passing jeepney while parked in Makati.'),
    (29, 'CLM-PRP-PH-2026-000001', 16, 12, 'PROPERTY', 'PH', 'SETTLED',       'MEDIUM', '2026-09-25', '2026-09-27', 'adj-003',
        'Typhoon damage to roof and windows in Quezon City. Awaiting contractor warranty sign-off.'),
    (30, 'CLM-PRP-PH-2026-000002', 16, 12, 'PROPERTY', 'PH', 'AWAITING_INFO', 'URGENT', '2026-11-12', '2026-11-13', 'adj-003',
        'Typhoon flooding of ground floor; appliances damaged. Awaiting proof of ownership.');

-- Running numbers continue from the highest number used per (type, market, year).
INSERT INTO claim_number_sequence (claim_type, market, claim_year, last_number)
SELECT type,
       market,
       CAST(SUBSTRING(claim_number, 12, 4) AS UNSIGNED),
       MAX(CAST(RIGHT(claim_number, 6) AS UNSIGNED))
FROM claim
GROUP BY type, market, CAST(SUBSTRING(claim_number, 12, 4) AS UNSIGNED);

-- ---------------------------------------------------------------------
-- Reserves: each row is the new outstanding reserve for the category.
-- Incurred = total paid + latest reserve per category.
-- ---------------------------------------------------------------------
INSERT INTO reserve (claim_id, category, amount, currency, reason, created_by, created_at) VALUES
    ( 1, 'INDEMNITY',      3500.00, 'SGD', 'Initial estimate from workshop quotation',             'adj-001', '2026-08-31 10:15:00'),
    ( 1, 'INDEMNITY',         0.00, 'SGD', 'Claim settled; reserve released',                      'adj-001', '2026-09-22 16:00:00'),
    ( 2, 'INDEMNITY',      6800.00, 'SGD', 'Initial estimate based on photos',                     'adj-001', '2026-10-22 11:00:00'),
    ( 2, 'EXPENSE',         450.00, 'SGD', 'Independent assessor fee',                             'adj-001', '2026-10-22 11:05:00'),
    ( 2, 'INDEMNITY',      8450.00, 'SGD', 'Workshop quotation received; extra door panel damage', 'adj-001', '2026-11-05 14:30:00'),
    ( 3, 'INDEMNITY',     18000.00, 'SGD', 'Initial estimate pending contractor assessment',       'adj-002', '2026-11-04 09:40:00'),
    ( 3, 'EXPENSE',        1200.00, 'SGD', 'Loss adjuster site visit',                             'adj-002', '2026-11-04 09:45:00'),
    ( 4, 'INDEMNITY',      1350.00, 'SGD', 'Windscreen replacement estimate',                      'adj-001', '2026-11-27 10:00:00'),
    ( 6, 'INDEMNITY',      5000.00, 'SGD', 'Initial reserve per list of stolen items',             'adj-002', '2026-12-12 15:20:00'),
    ( 7, 'INDEMNITY',    850000.00, 'HKD', 'Initial reserve for fire damage',                      'adj-003', '2025-12-10 10:00:00'),
    ( 7, 'EXPENSE',       45000.00, 'HKD', 'Loss adjuster appointed',                              'adj-003', '2025-12-10 10:05:00'),
    ( 7, 'INDEMNITY',   1250000.00, 'HKD', 'Increased after interim report: structural damage',    'adj-003', '2026-03-18 15:00:00'),
    ( 7, 'INDEMNITY',    850000.00, 'HKD', 'Reduced after interim payment',                        'adj-003', '2026-04-30 17:00:00'),
    ( 8, 'INDEMNITY',     22000.00, 'HKD', 'Initial estimate from workshop',                       'adj-003', '2026-09-08 09:30:00'),
    ( 8, 'INDEMNITY',         0.00, 'HKD', 'Claim settled; reserve released',                      'adj-003', '2026-10-06 16:00:00'),
    ( 8, 'INDEMNITY',      4500.00, 'HKD', 'Reopened: radiator leak linked to original collision', 'adj-003', '2026-12-03 10:30:00'),
    ( 9, 'INDEMNITY',     15000.00, 'HKD', 'Initial estimate pending coverage review',             'adj-002', '2026-10-03 11:00:00'),
    ( 9, 'INDEMNITY',         0.00, 'HKD', 'Claim declined: gradual seepage excluded',             'adj-002', '2026-10-24 10:00:00'),
    (10, 'INDEMNITY',     68000.00, 'HKD', 'Initial estimate for flooring and furniture',          'adj-002', '2026-11-12 10:30:00'),
    (10, 'INDEMNITY',     74500.00, 'HKD', 'Contractor quotation incl. furniture replacement',     'adj-002', '2026-11-27 14:00:00'),
    (10, 'INDEMNITY',     44500.00, 'HKD', 'Reduced after interim payment',                        'adj-002', '2026-12-08 16:00:00'),
    (11, 'INDEMNITY',    120000.00, 'HKD', 'Initial reserve for glass and stock damage',           'adj-003', '2026-11-29 09:00:00'),
    (11, 'EXPENSE',        8000.00, 'HKD', 'Emergency glazing and loss adjuster',                  'adj-003', '2026-11-29 09:10:00'),
    (12, 'INDEMNITY',      6000.00, 'HKD', 'Initial estimate',                                     'adj-003', '2026-12-12 14:00:00'),
    (13, 'INDEMNITY',      2800.00, 'MYR', 'Initial estimate from workshop',                       'adj-001', '2026-08-19 10:00:00'),
    (13, 'INDEMNITY',         0.00, 'MYR', 'Claim settled; reserve released',                      'adj-001', '2026-09-10 15:00:00'),
    (14, 'INDEMNITY',     25000.00, 'MYR', 'Initial reserve for flood damage',                     'adj-001', '2026-11-03 09:30:00'),
    (14, 'INDEMNITY',     38000.00, 'MYR', 'Engine replacement required per workshop report',      'adj-001', '2026-11-24 11:45:00'),
    (15, 'INDEMNITY',      1850.00, 'MYR', 'Windscreen replacement quotation',                     'adj-001', '2026-11-24 10:00:00'),
    (17, 'INDEMNITY',     22000.00, 'MYR', 'Initial estimate for roof and interior repairs',       'adj-002', '2026-11-21 10:00:00'),
    (18, 'INDEMNITY',     14500.00, 'MYR', 'Initial reserve per list of stolen items',             'adj-002', '2026-12-07 11:00:00'),
    (19, 'INDEMNITY',     65000.00, 'THB', 'Initial estimate from workshop',                       'adj-003', '2026-09-15 10:00:00'),
    (19, 'INDEMNITY',     72000.00, 'THB', 'Hidden damage found during repair',                    'adj-003', '2026-09-30 14:00:00'),
    (19, 'INDEMNITY',         0.00, 'THB', 'Claim settled; reserve released',                      'adj-003', '2026-10-20 16:00:00'),
    (20, 'INDEMNITY',      8000.00, 'THB', 'Initial estimate',                                     'adj-003', '2026-12-03 10:00:00'),
    (21, 'INDEMNITY',   1800000.00, 'THB', 'Initial reserve for inventory and machinery',          'adj-003', '2026-10-12 10:00:00'),
    (21, 'EXPENSE',       60000.00, 'THB', 'Loss adjuster and machinery engineer',                 'adj-003', '2026-10-12 10:10:00'),
    (21, 'INDEMNITY',   2400000.00, 'THB', 'Increased after machinery inspection report',          'adj-003', '2026-11-20 15:00:00'),
    (21, 'INDEMNITY',   1900000.00, 'THB', 'Reduced after interim payment',                        'adj-003', '2026-11-28 16:00:00'),
    (22, 'INDEMNITY',    350000.00, 'THB', 'Initial reserve pending site inspection',              'adj-003', '2026-12-10 16:00:00'),
    (23, 'INDEMNITY',  12500000.00, 'IDR', 'Initial estimate from workshop',                       'adj-002', '2026-08-07 10:00:00'),
    (23, 'INDEMNITY',         0.00, 'IDR', 'Claim settled; reserve released',                      'adj-002', '2026-08-28 15:00:00'),
    (23, 'INDEMNITY',   2000000.00, 'IDR', 'Reopened: faulty replacement headlamp',                'adj-002', '2026-12-10 11:00:00'),
    (24, 'INDEMNITY',  35000000.00, 'IDR', 'Initial estimate pending coverage review',             'adj-002', '2026-10-29 10:00:00'),
    (24, 'INDEMNITY',         0.00, 'IDR', 'Claim declined: driver not licensed (exclusion)',      'adj-002', '2026-11-12 11:00:00'),
    (25, 'INDEMNITY', 420000000.00, 'IDR', 'Theft: reserve at agreed vehicle value',               'adj-002', '2026-12-05 10:00:00'),
    (26, 'INDEMNITY', 275000000.00, 'IDR', 'Initial reserve for structural repairs',               'adj-002', '2026-11-07 10:00:00'),
    (26, 'EXPENSE',    15000000.00, 'IDR', 'Structural engineer assessment',                       'adj-002', '2026-11-07 10:10:00'),
    (27, 'INDEMNITY',    950000.00, 'PHP', 'Initial estimate from workshop',                       'adj-001', '2026-10-21 10:00:00'),
    (27, 'INDEMNITY',   1180000.00, 'PHP', 'Declared total loss; market value assessment',         'adj-001', '2026-11-04 14:00:00'),
    (28, 'INDEMNITY',      7500.00, 'PHP', 'Initial estimate for side mirror replacement',         'adj-001', '2026-12-15 16:00:00'),
    (29, 'INDEMNITY',    180000.00, 'PHP', 'Initial estimate for roof and windows',                'adj-003', '2026-09-29 10:00:00'),
    (29, 'INDEMNITY',         0.00, 'PHP', 'Claim settled; reserve released',                      'adj-003', '2026-11-03 16:00:00'),
    (30, 'INDEMNITY',    420000.00, 'PHP', 'Initial reserve for flood damage',                     'adj-003', '2026-11-15 10:00:00'),
    (30, 'EXPENSE',       25000.00, 'PHP', 'Loss adjuster appointed',                              'adj-003', '2026-11-15 10:10:00');

-- ---------------------------------------------------------------------
-- Payments (net of policy excess)
-- ---------------------------------------------------------------------
INSERT INTO payment (claim_id, amount, currency, paid_date, created_at) VALUES
    ( 1,     3200.00, 'SGD', '2026-09-22', '2026-09-22 15:30:00'),
    ( 7,   400000.00, 'HKD', '2026-04-30', '2026-04-30 16:30:00'),
    ( 8,    19800.00, 'HKD', '2026-10-06', '2026-10-06 16:00:00'),
    (10,    30000.00, 'HKD', '2026-12-08', '2026-12-08 15:30:00'),
    (13,     2450.00, 'MYR', '2026-09-10', '2026-09-10 14:30:00'),
    (19,    67000.00, 'THB', '2026-10-20', '2026-10-20 15:30:00'),
    (21,   500000.00, 'THB', '2026-11-28', '2026-11-28 15:30:00'),
    (23, 11800000.00, 'IDR', '2026-08-28', '2026-08-28 14:30:00'),
    (29,   162000.00, 'PHP', '2026-11-03', '2026-11-03 15:30:00');

-- ---------------------------------------------------------------------
-- Audit trail (claim_event)
-- ---------------------------------------------------------------------
-- Claim registered (first notification of loss)
INSERT INTO claim_event (claim_id, event_type, to_status, details, actor, created_at)
SELECT id, 'CLAIM_CREATED', 'FNOL', CONCAT('Claim ', claim_number, ' registered'), 'system',
       TIMESTAMP(reported_date, '09:00:00')
FROM claim;

-- Adjuster assigned
INSERT INTO claim_event (claim_id, event_type, details, actor, created_at)
SELECT id, 'ADJUSTER_ASSIGNED', CONCAT('Assigned to ', assigned_adjuster), 'system',
       TIMESTAMP(reported_date, '09:05:00')
FROM claim
WHERE assigned_adjuster IS NOT NULL;

-- Status changes. Each claim's last event ends in its current status.
INSERT INTO claim_event (claim_id, event_type, from_status, to_status, details, actor, created_at) VALUES
    -- 1: full happy path with an info request, now CLOSED
    ( 1, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-001', '2026-08-31 10:00:00'),
    ( 1, 'STATUS_CHANGED', 'UNDER_REVIEW',  'AWAITING_INFO', 'Requested workshop quotation',                    'adj-001', '2026-09-01 10:00:00'),
    ( 1, 'STATUS_CHANGED', 'AWAITING_INFO', 'UNDER_REVIEW',  'Quotation received',                              'adj-001', '2026-09-04 11:00:00'),
    ( 1, 'STATUS_CHANGED', 'UNDER_REVIEW',  'APPROVED',      'Repair cost within policy limit',                 'adj-001', '2026-09-07 11:00:00'),
    ( 1, 'STATUS_CHANGED', 'APPROVED',      'IN_REPAIR',     'Vehicle booked in at Merlion Auto Works',         'adj-001', '2026-09-08 09:30:00'),
    ( 1, 'STATUS_CHANGED', 'IN_REPAIR',     'SETTLED',       'Paid in full',                                    'adj-001', '2026-09-22 16:05:00'),
    ( 1, 'STATUS_CHANGED', 'SETTLED',       'CLOSED',        NULL,                                              'adj-001', '2026-09-29 10:00:00'),
    -- 2: IN_REPAIR
    ( 2, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-001', '2026-10-22 10:45:00'),
    ( 2, 'STATUS_CHANGED', 'UNDER_REVIEW',  'APPROVED',      'Third party liability confirmed',                 'adj-001', '2026-11-12 10:00:00'),
    ( 2, 'STATUS_CHANGED', 'APPROVED',      'IN_REPAIR',     'Vehicle booked in at Merlion Auto Works',         'adj-001', '2026-11-14 09:30:00'),
    -- 3: UNDER_REVIEW
    ( 3, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-002', '2026-11-04 09:30:00'),
    -- 4: AWAITING_INFO
    ( 4, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-001', '2026-11-27 09:45:00'),
    ( 4, 'STATUS_CHANGED', 'UNDER_REVIEW',  'AWAITING_INFO', 'Requested workshop quotation',                    'adj-001', '2026-11-28 10:00:00'),
    -- 7: AWAITING_INFO (2025 claim)
    ( 7, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-003', '2025-12-10 09:30:00'),
    ( 7, 'STATUS_CHANGED', 'UNDER_REVIEW',  'AWAITING_INFO', 'Awaiting final loss adjuster report',             'adj-003', '2026-05-15 10:00:00'),
    -- 8: CLOSED then REOPENED
    ( 8, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-003', '2026-09-07 10:00:00'),
    ( 8, 'STATUS_CHANGED', 'UNDER_REVIEW',  'APPROVED',      NULL,                                              'adj-003', '2026-09-14 11:00:00'),
    ( 8, 'STATUS_CHANGED', 'APPROVED',      'IN_REPAIR',     'Vehicle booked in at Kowloon Panel & Paint',      'adj-003', '2026-09-15 09:30:00'),
    ( 8, 'STATUS_CHANGED', 'IN_REPAIR',     'SETTLED',       'Paid in full',                                    'adj-003', '2026-10-06 16:05:00'),
    ( 8, 'STATUS_CHANGED', 'SETTLED',       'CLOSED',        NULL,                                              'adj-003', '2026-10-13 10:00:00'),
    ( 8, 'STATUS_CHANGED', 'CLOSED',        'REOPENED',      'Claimant reported radiator leak linked to original collision', 'adj-003', '2026-12-03 10:00:00'),
    -- 9: REJECTED then CLOSED
    ( 9, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-002', '2026-10-03 10:30:00'),
    ( 9, 'STATUS_CHANGED', 'UNDER_REVIEW',  'REJECTED',      'Gradual seepage excluded under policy wording',   'adj-002', '2026-10-24 10:05:00'),
    ( 9, 'STATUS_CHANGED', 'REJECTED',      'CLOSED',        'No appeal received within 14 days',               'adj-002', '2026-11-07 10:00:00'),
    -- 10: IN_REPAIR after an info request
    (10, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-002', '2026-11-12 10:00:00'),
    (10, 'STATUS_CHANGED', 'UNDER_REVIEW',  'AWAITING_INFO', 'Requested contractor quotation',                  'adj-002', '2026-11-14 10:00:00'),
    (10, 'STATUS_CHANGED', 'AWAITING_INFO', 'UNDER_REVIEW',  'Quotation received',                              'adj-002', '2026-11-27 13:30:00'),
    (10, 'STATUS_CHANGED', 'UNDER_REVIEW',  'APPROVED',      NULL,                                              'adj-002', '2026-12-01 11:00:00'),
    (10, 'STATUS_CHANGED', 'APPROVED',      'IN_REPAIR',     'Harbour Building Services started works',         'adj-002', '2026-12-03 09:30:00'),
    -- 11: UNDER_REVIEW
    (11, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-003', '2026-11-29 08:45:00'),
    -- 13: CLOSED
    (13, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-001', '2026-08-18 10:00:00'),
    (13, 'STATUS_CHANGED', 'UNDER_REVIEW',  'APPROVED',      NULL,                                              'adj-001', '2026-09-02 11:00:00'),
    (13, 'STATUS_CHANGED', 'APPROVED',      'IN_REPAIR',     'Vehicle booked in at Klang Valley Auto Body',     'adj-001', '2026-09-03 09:30:00'),
    (13, 'STATUS_CHANGED', 'IN_REPAIR',     'SETTLED',       'Paid in full',                                    'adj-001', '2026-09-10 15:05:00'),
    (13, 'STATUS_CHANGED', 'SETTLED',       'CLOSED',        NULL,                                              'adj-001', '2026-09-17 10:00:00'),
    -- 14: APPROVED after an info request
    (14, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-001', '2026-11-02 10:00:00'),
    (14, 'STATUS_CHANGED', 'UNDER_REVIEW',  'AWAITING_INFO', 'Requested workshop inspection report',            'adj-001', '2026-11-05 10:00:00'),
    (14, 'STATUS_CHANGED', 'AWAITING_INFO', 'UNDER_REVIEW',  'Inspection report received',                      'adj-001', '2026-11-24 11:30:00'),
    (14, 'STATUS_CHANGED', 'UNDER_REVIEW',  'APPROVED',      'Engine replacement approved',                     'adj-001', '2026-11-26 10:00:00'),
    -- 15: APPROVED
    (15, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-001', '2026-11-24 09:45:00'),
    (15, 'STATUS_CHANGED', 'UNDER_REVIEW',  'APPROVED',      NULL,                                              'adj-001', '2026-11-26 10:30:00'),
    -- 17: AWAITING_INFO
    (17, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-002', '2026-11-21 09:45:00'),
    (17, 'STATUS_CHANGED', 'UNDER_REVIEW',  'AWAITING_INFO', 'Requested roof photos and contractor quotation',  'adj-002', '2026-11-25 10:00:00'),
    -- 18: UNDER_REVIEW
    (18, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-002', '2026-12-07 10:30:00'),
    -- 19: SETTLED
    (19, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-003', '2026-09-14 10:00:00'),
    (19, 'STATUS_CHANGED', 'UNDER_REVIEW',  'APPROVED',      NULL,                                              'adj-003', '2026-09-16 11:00:00'),
    (19, 'STATUS_CHANGED', 'APPROVED',      'IN_REPAIR',     'Vehicle booked in at Chao Phraya Collision Centre', 'adj-003', '2026-09-17 09:30:00'),
    (19, 'STATUS_CHANGED', 'IN_REPAIR',     'SETTLED',       'Paid in full; awaiting third-party recovery',     'adj-003', '2026-10-20 16:05:00'),
    -- 20: AWAITING_INFO
    (20, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-003', '2026-12-03 09:45:00'),
    (20, 'STATUS_CHANGED', 'UNDER_REVIEW',  'AWAITING_INFO', 'Requested repair quotation',                      'adj-003', '2026-12-04 10:00:00'),
    -- 21: IN_REPAIR after an info request
    (21, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-003', '2026-10-11 10:00:00'),
    (21, 'STATUS_CHANGED', 'UNDER_REVIEW',  'AWAITING_INFO', 'Requested inventory records and machinery logs',  'adj-003', '2026-10-15 10:00:00'),
    (21, 'STATUS_CHANGED', 'AWAITING_INFO', 'UNDER_REVIEW',  'Records received',                                'adj-003', '2026-11-18 14:00:00'),
    (21, 'STATUS_CHANGED', 'UNDER_REVIEW',  'APPROVED',      NULL,                                              'adj-003', '2026-11-25 11:00:00'),
    (21, 'STATUS_CHANGED', 'APPROVED',      'IN_REPAIR',     'Siam Property Restoration engaged',               'adj-003', '2026-11-27 09:30:00'),
    -- 23: CLOSED then REOPENED
    (23, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-002', '2026-08-06 10:00:00'),
    (23, 'STATUS_CHANGED', 'UNDER_REVIEW',  'APPROVED',      NULL,                                              'adj-002', '2026-08-12 11:00:00'),
    (23, 'STATUS_CHANGED', 'APPROVED',      'IN_REPAIR',     'Vehicle booked in at Bengkel Nusantara Jaya',     'adj-002', '2026-08-13 09:30:00'),
    (23, 'STATUS_CHANGED', 'IN_REPAIR',     'SETTLED',       'Paid in full',                                    'adj-002', '2026-08-28 15:05:00'),
    (23, 'STATUS_CHANGED', 'SETTLED',       'CLOSED',        NULL,                                              'adj-002', '2026-09-04 10:00:00'),
    (23, 'STATUS_CHANGED', 'CLOSED',        'REOPENED',      'Replacement headlamp faulty; further repair requested', 'adj-002', '2026-12-10 10:30:00'),
    -- 24: REJECTED
    (24, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-002', '2026-10-29 09:45:00'),
    (24, 'STATUS_CHANGED', 'UNDER_REVIEW',  'REJECTED',      'Driver not licensed: policy exclusion',           'adj-002', '2026-11-12 11:05:00'),
    -- 25, 26: UNDER_REVIEW
    (25, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-002', '2026-12-05 09:45:00'),
    (26, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-002', '2026-11-07 09:45:00'),
    -- 27: APPROVED (total loss)
    (27, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-001', '2026-10-20 10:00:00'),
    (27, 'STATUS_CHANGED', 'UNDER_REVIEW',  'APPROVED',      'Total loss settlement approved',                  'adj-001', '2026-11-06 11:00:00'),
    -- 29: SETTLED
    (29, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-003', '2026-09-28 10:00:00'),
    (29, 'STATUS_CHANGED', 'UNDER_REVIEW',  'APPROVED',      NULL,                                              'adj-003', '2026-10-22 11:00:00'),
    (29, 'STATUS_CHANGED', 'APPROVED',      'IN_REPAIR',     'Contractor started roof repairs',                 'adj-003', '2026-10-24 09:30:00'),
    (29, 'STATUS_CHANGED', 'IN_REPAIR',     'SETTLED',       'Paid in full; awaiting contractor warranty sign-off', 'adj-003', '2026-11-03 16:05:00'),
    -- 30: AWAITING_INFO
    (30, 'STATUS_CHANGED', 'FNOL',          'UNDER_REVIEW',  NULL,                                              'adj-003', '2026-11-14 10:00:00'),
    (30, 'STATUS_CHANGED', 'UNDER_REVIEW',  'AWAITING_INFO', 'Requested proof of ownership for appliances',     'adj-003', '2026-11-20 10:00:00');
    -- Claims 5, 6, 12, 16, 22, 28 are still FNOL: no status change yet.

-- Reserve changes
INSERT INTO claim_event (claim_id, event_type, details, actor, created_at)
SELECT claim_id, 'RESERVE_ADJUSTED',
       CONCAT(category, ' reserve set to ', currency, ' ', FORMAT(amount, 2), ' - ', reason),
       created_by, created_at
FROM reserve;

-- Payments (actor = the claim's adjuster)
INSERT INTO claim_event (claim_id, event_type, details, actor, created_at)
SELECT p.claim_id, 'PAYMENT_RECORDED',
       CONCAT('Payment of ', p.currency, ' ', FORMAT(p.amount, 2), ' on ', p.paid_date),
       c.assigned_adjuster, p.created_at
FROM payment p
JOIN claim c ON c.id = p.claim_id;
