-- ============================================================
-- Demo Users (password: Demo@123 BCrypt strength=12)
-- ============================================================
INSERT INTO users (id, name, email, phone, password_hash, role, kyc_status, mandate_status, mandate_reference_id, wallet_balance, created_at, updated_at, created_by, updated_by)
VALUES
    ('b1000000-0000-0000-0000-000000000001', 'Ananya Sharma',  'ananya@example.com',  '9876543210',
     '$2b$12$Y4v8LV6fNhPjr8druuAvbeOKfJe7YzEz4EqYnZ4j0OcXP2zjQo6Gm',
     'USER', 'VERIFIED', 'ACTIVE', 'NACH-DEMO-001', 1200.0000,
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),

    ('b2000000-0000-0000-0000-000000000002', 'Rohan Mehta',    'rohan@example.com',    '9765432109',
     '$2b$12$Y4v8LV6fNhPjr8druuAvbeOKfJe7YzEz4EqYnZ4j0OcXP2zjQo6Gm',
     'USER', 'VERIFIED', 'ACTIVE', 'NACH-DEMO-002', 800.0000,
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),

    ('b3000000-0000-0000-0000-000000000003', 'Priya Nair',     'priya@example.com',    '9654321098',
     '$2b$12$Y4v8LV6fNhPjr8druuAvbeOKfJe7YzEz4EqYnZ4j0OcXP2zjQo6Gm',
     'USER', 'VERIFIED', 'ACTIVE', 'NACH-DEMO-003', 2400.0000,
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system');

-- ============================================================
-- Credit Cards (billing cycle start day / due day)
-- Ananya: due 5th  | Rohan: due 20th | Priya: due 28th
-- ============================================================
INSERT INTO credit_cards (id, user_id, bank_name, card_nickname, last_4_digits,
    billing_cycle_start_day, due_day_of_month, current_outstanding, last_statement_amount,
    statement_fetch_method, is_active, created_at, updated_at, created_by, updated_by)
VALUES
    ('c1000000-0000-0000-0000-000000000001', 'b1000000-0000-0000-0000-000000000001',
     'HDFC Bank', 'Ananya HDFC Millennia', '4321', 25, 5,  12500.0000, 12500.0000, 'MANUAL', TRUE,
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),

    ('c2000000-0000-0000-0000-000000000002', 'b2000000-0000-0000-0000-000000000002',
     'ICICI Bank', 'Rohan Amazon Pay Card',  '8765', 10, 20, 18750.0000, 18750.0000, 'MANUAL', TRUE,
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),

    ('c3000000-0000-0000-0000-000000000003', 'b3000000-0000-0000-0000-000000000003',
     'Axis Bank',  'Priya Magnus Card',      '2468', 18, 28, 31200.0000, 31200.0000, 'MANUAL', TRUE,
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system');

-- ============================================================
-- Card Statements (last 3 months — PAID; current month — PENDING)
-- Statement IDs: s1* Ananya, s2* Rohan, s3* Priya
-- ============================================================

-- ---------- Ananya (due 5th each month) ----------
INSERT INTO card_statements (id, card_id, statement_month, total_due, minimum_due, total_spend,
    statement_date, due_date, payment_status, paid_at, paid_from_pool, created_at, updated_at, created_by, updated_by)
VALUES
    ('e1000000-0000-0000-0000-000000000001', 'c1000000-0000-0000-0000-000000000001',
     '2025-11', 11000.0000, 1100.0000, 13200.0000, '2025-11-25', '2025-12-05', 'PAID', '2025-12-05 07:10:00', TRUE,
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),

    ('e1000000-0000-0000-0000-000000000002', 'c1000000-0000-0000-0000-000000000001',
     '2025-12', 12000.0000, 1200.0000, 14400.0000, '2025-12-25', '2026-01-05', 'PAID', '2026-01-05 07:08:00', TRUE,
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),

    ('e1000000-0000-0000-0000-000000000003', 'c1000000-0000-0000-0000-000000000001',
     '2026-01', 12500.0000, 1250.0000, 15000.0000, '2026-01-25', '2026-02-05', 'PAID', '2026-02-05 07:05:00', TRUE,
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),

    ('e1000000-0000-0000-0000-000000000004', 'c1000000-0000-0000-0000-000000000001',
     '2026-02', 12500.0000, 1250.0000, 15000.0000, '2026-02-25', '2026-03-05', 'PENDING', NULL, FALSE,
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system');

-- ---------- Rohan (due 20th each month) ----------
INSERT INTO card_statements (id, card_id, statement_month, total_due, minimum_due, total_spend,
    statement_date, due_date, payment_status, paid_at, paid_from_pool, created_at, updated_at, created_by, updated_by)
VALUES
    ('e2000000-0000-0000-0000-000000000001', 'c2000000-0000-0000-0000-000000000002',
     '2025-11', 17500.0000, 1750.0000, 21000.0000, '2025-11-10', '2025-11-20', 'PAID', '2025-11-20 07:12:00', TRUE,
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),

    ('e2000000-0000-0000-0000-000000000002', 'c2000000-0000-0000-0000-000000000002',
     '2025-12', 18000.0000, 1800.0000, 21600.0000, '2025-12-10', '2025-12-20', 'PAID', '2025-12-20 07:11:00', TRUE,
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),

    ('e2000000-0000-0000-0000-000000000003', 'c2000000-0000-0000-0000-000000000002',
     '2026-01', 18750.0000, 1875.0000, 22500.0000, '2026-01-10', '2026-01-20', 'PAID', '2026-01-20 07:09:00', TRUE,
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),

    ('e2000000-0000-0000-0000-000000000004', 'c2000000-0000-0000-0000-000000000002',
     '2026-02', 18750.0000, 1875.0000, 22500.0000, '2026-02-10', '2026-02-20', 'PENDING', NULL, FALSE,
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system');

-- ---------- Priya (due 28th each month) ----------
INSERT INTO card_statements (id, card_id, statement_month, total_due, minimum_due, total_spend,
    statement_date, due_date, payment_status, paid_at, paid_from_pool, created_at, updated_at, created_by, updated_by)
VALUES
    ('e3000000-0000-0000-0000-000000000001', 'c3000000-0000-0000-0000-000000000003',
     '2025-11', 29000.0000, 2900.0000, 34800.0000, '2025-11-18', '2025-11-28', 'PAID', '2025-11-28 07:15:00', TRUE,
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),

    ('e3000000-0000-0000-0000-000000000002', 'c3000000-0000-0000-0000-000000000003',
     '2025-12', 30000.0000, 3000.0000, 36000.0000, '2025-12-18', '2025-12-28', 'PAID', '2025-12-28 07:14:00', TRUE,
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),

    ('e3000000-0000-0000-0000-000000000003', 'c3000000-0000-0000-0000-000000000003',
     '2026-01', 31200.0000, 3120.0000, 37440.0000, '2026-01-18', '2026-01-28', 'PAID', '2026-01-28 07:13:00', TRUE,
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),

    ('e3000000-0000-0000-0000-000000000004', 'c3000000-0000-0000-0000-000000000003',
     '2026-02', 31200.0000, 3120.0000, 37440.0000, '2026-02-18', '2026-02-28', 'PENDING', NULL, FALSE,
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system');

-- ============================================================
-- Pool Account (singleton id=1 already exists from V4)
-- Corpus ₹5,00,000 | Liquid ₹1,00,000 | Invested ₹4,00,000 | ratio=20% | GREEN
-- ============================================================
UPDATE pool_account
SET total_corpus      = 500000.0000,
    liquid_balance    = 100000.0000,
    invested_balance  = 400000.0000,
    liquidity_ratio   = 20.00,
    status            = 'GREEN',
    last_updated_at   = CURRENT_TIMESTAMP
WHERE id = 1;

-- ============================================================
-- Pool Ledger — past deposits (ALLOCATED, all 9 paid statements)
-- ============================================================
INSERT INTO pool_ledger (id, user_id, card_statement_id, deposit_amount, deposited_at,
    used_for_payment, used_for_user_id, used_at, status, created_at, updated_at, created_by, updated_by)
VALUES
    -- Ananya's contributions (ALLOCATED for her own bills)
    ('fa100000-0000-0000-0000-000000000001', 'b1000000-0000-0000-0000-000000000001',
     'e1000000-0000-0000-0000-000000000001', 11000.0000, '2025-12-01 06:05:00',
     TRUE, 'b1000000-0000-0000-0000-000000000001', '2025-12-05 07:10:00', 'ALLOCATED',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),
    ('fa100000-0000-0000-0000-000000000002', 'b1000000-0000-0000-0000-000000000001',
     'e1000000-0000-0000-0000-000000000002', 12000.0000, '2026-01-01 06:04:00',
     TRUE, 'b1000000-0000-0000-0000-000000000001', '2026-01-05 07:08:00', 'ALLOCATED',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),
    ('fa100000-0000-0000-0000-000000000003', 'b1000000-0000-0000-0000-000000000001',
     'e1000000-0000-0000-0000-000000000003', 12500.0000, '2026-02-01 06:03:00',
     TRUE, 'b1000000-0000-0000-0000-000000000001', '2026-02-05 07:05:00', 'ALLOCATED',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),

    -- Rohan's contributions (ALLOCATED for his own bills)
    ('fa200000-0000-0000-0000-000000000001', 'b2000000-0000-0000-0000-000000000002',
     'e2000000-0000-0000-0000-000000000001', 17500.0000, '2025-11-15 06:06:00',
     TRUE, 'b2000000-0000-0000-0000-000000000002', '2025-11-20 07:12:00', 'ALLOCATED',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),
    ('fa200000-0000-0000-0000-000000000002', 'b2000000-0000-0000-0000-000000000002',
     'e2000000-0000-0000-0000-000000000002', 18000.0000, '2025-12-15 06:05:00',
     TRUE, 'b2000000-0000-0000-0000-000000000002', '2025-12-20 07:11:00', 'ALLOCATED',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),
    ('fa200000-0000-0000-0000-000000000003', 'b2000000-0000-0000-0000-000000000002',
     'e2000000-0000-0000-0000-000000000003', 18750.0000, '2026-01-15 06:04:00',
     TRUE, 'b2000000-0000-0000-0000-000000000002', '2026-01-20 07:09:00', 'ALLOCATED',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),

    -- Priya's contributions (ALLOCATED for her own bills)
    ('fa300000-0000-0000-0000-000000000001', 'b3000000-0000-0000-0000-000000000003',
     'e3000000-0000-0000-0000-000000000001', 29000.0000, '2025-11-20 06:07:00',
     TRUE, 'b3000000-0000-0000-0000-000000000003', '2025-11-28 07:15:00', 'ALLOCATED',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),
    ('fa300000-0000-0000-0000-000000000002', 'b3000000-0000-0000-0000-000000000003',
     'e3000000-0000-0000-0000-000000000002', 30000.0000, '2025-12-20 06:06:00',
     TRUE, 'b3000000-0000-0000-0000-000000000003', '2025-12-28 07:14:00', 'ALLOCATED',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),
    ('fa300000-0000-0000-0000-000000000003', 'b3000000-0000-0000-0000-000000000003',
     'e3000000-0000-0000-0000-000000000003', 31200.0000, '2026-01-20 06:05:00',
     TRUE, 'b3000000-0000-0000-0000-000000000003', '2026-01-28 07:13:00', 'ALLOCATED',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system');

-- ============================================================
-- Pool Liquidity Log — last 3 snapshots
-- ============================================================
INSERT INTO pool_liquidity_log (id, liquidity_ratio, liquid_balance, invested_balance, total_corpus, pool_status, recorded_at)
VALUES
    ('ab100000-0000-0000-0000-000000000001', 22.50, 112500.0000, 387500.0000, 500000.0000, 'GREEN', '2025-12-01 08:00:00'),
    ('ab100000-0000-0000-0000-000000000002', 21.00, 105000.0000, 395000.0000, 500000.0000, 'GREEN', '2026-01-01 08:00:00'),
    ('ab100000-0000-0000-0000-000000000003', 20.00, 100000.0000, 400000.0000, 500000.0000, 'GREEN', '2026-02-01 08:00:00');

-- ============================================================
-- Bond Investments (2 active bonds)
-- ============================================================
INSERT INTO bond_investments (id, bond_ref, bond_name, issuer_name, invested_amount, interest_rate,
    tenure_months, start_date, maturity_date, current_value, accrued_interest, status,
    created_at, updated_at, created_by, updated_by)
VALUES
    ('bd100000-0000-0000-0000-000000000001',
     'BOND-DEMO-001',
     'HDFC Corporate Bond Series A',
     'HDFC Ltd',
     250000.0000,
     12.0,
     12,
     '2025-08-01',
     '2026-08-01',
     268493.1506,   -- 250000 * (1 + 0.12 * 180/365)
     18493.1506,
     'ACTIVE',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),

    ('bd200000-0000-0000-0000-000000000002',
     'BOND-DEMO-002',
     'Bajaj Finance NCD Series B',
     'Bajaj Finance Ltd',
     150000.0000,
     12.0,
     12,
     '2025-10-01',
     '2026-10-01',
     158301.3699,   -- 150000 * (1 + 0.12 * 120/365)
     8301.3699,
     'ACTIVE',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system');

-- ============================================================
-- Cashback Ledger (3 months per user)
-- Formula: net = gross * 60% ; platform = gross * 40%
-- Avg contributions (approx):
--   Ananya: ~11,833  Rohan: ~18,083  Priya: ~30,067
--   Total avg corpus: ~60,000
--   Bond return per month (12% p.a. of 500000): ~5000
--   User share ∝ avg contribution / total avg corpus
-- ============================================================
INSERT INTO cashback_ledger (id, user_id, month, avg_pool_contribution, gross_bond_return_share,
    platform_fee_deducted, net_cashback, credited_to_wallet, credited_at,
    created_at, updated_at, created_by, updated_by)
VALUES
    -- November 2025 cashback (credited 1 Dec 2025)
    ('cb100000-0000-0000-0000-000000000001', 'b1000000-0000-0000-0000-000000000001',
     '2025-11', 11000.0000, 982.14, 392.86, 589.29, TRUE, '2025-12-01 09:05:00',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),
    ('cb200000-0000-0000-0000-000000000001', 'b2000000-0000-0000-0000-000000000002',
     '2025-11', 17500.0000, 1562.50, 625.00, 937.50, TRUE, '2025-12-01 09:05:00',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),
    ('cb300000-0000-0000-0000-000000000001', 'b3000000-0000-0000-0000-000000000003',
     '2025-11', 29000.0000, 2589.29, 1035.71, 1553.57, TRUE, '2025-12-01 09:05:00',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),

    -- December 2025 cashback (credited 1 Jan 2026)
    ('cb100000-0000-0000-0000-000000000002', 'b1000000-0000-0000-0000-000000000001',
     '2025-12', 12000.0000, 1071.43, 428.57, 642.86, TRUE, '2026-01-01 09:04:00',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),
    ('cb200000-0000-0000-0000-000000000002', 'b2000000-0000-0000-0000-000000000002',
     '2025-12', 18000.0000, 1607.14, 642.86, 964.29, TRUE, '2026-01-01 09:04:00',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),
    ('cb300000-0000-0000-0000-000000000002', 'b3000000-0000-0000-0000-000000000003',
     '2025-12', 30000.0000, 2678.57, 1071.43, 1607.14, TRUE, '2026-01-01 09:04:00',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),

    -- January 2026 cashback (credited 1 Feb 2026)
    ('cb100000-0000-0000-0000-000000000003', 'b1000000-0000-0000-0000-000000000001',
     '2026-01', 12500.0000, 1116.07, 446.43, 669.64, TRUE, '2026-02-01 09:03:00',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),
    ('cb200000-0000-0000-0000-000000000003', 'b2000000-0000-0000-0000-000000000002',
     '2026-01', 18750.0000, 1674.11, 669.64, 1004.46, TRUE, '2026-02-01 09:03:00',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),
    ('cb300000-0000-0000-0000-000000000003', 'b3000000-0000-0000-0000-000000000003',
     '2026-01', 31200.0000, 2787.50, 1115.00, 1672.50, TRUE, '2026-02-01 09:03:00',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system');

-- ============================================================
-- Payment Transactions (one per paid statement)
-- ============================================================
INSERT INTO payment_transactions (id, card_statement_id, user_id, amount,
    payment_method, bank_reference_id, status, initiated_at, completed_at,
    created_at, updated_at, created_by, updated_by)
VALUES
    -- Ananya's 3 paid transactions
    ('dd100000-0000-0000-0000-000000000001', 'e1000000-0000-0000-0000-000000000001',
     'b1000000-0000-0000-0000-000000000001', 11000.0000, 'POOL', 'BBPS-ANANYA-NOV25',
     'SUCCESS', '2025-12-05 07:00:00', '2025-12-05 07:10:00',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),
    ('dd100000-0000-0000-0000-000000000002', 'e1000000-0000-0000-0000-000000000002',
     'b1000000-0000-0000-0000-000000000001', 12000.0000, 'POOL', 'BBPS-ANANYA-DEC25',
     'SUCCESS', '2026-01-05 07:00:00', '2026-01-05 07:08:00',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),
    ('dd100000-0000-0000-0000-000000000003', 'e1000000-0000-0000-0000-000000000003',
     'b1000000-0000-0000-0000-000000000001', 12500.0000, 'POOL', 'BBPS-ANANYA-JAN26',
     'SUCCESS', '2026-02-05 07:00:00', '2026-02-05 07:05:00',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),

    -- Rohan's 3 paid transactions
    ('dd200000-0000-0000-0000-000000000001', 'e2000000-0000-0000-0000-000000000001',
     'b2000000-0000-0000-0000-000000000002', 17500.0000, 'POOL', 'BBPS-ROHAN-NOV25',
     'SUCCESS', '2025-11-20 07:00:00', '2025-11-20 07:12:00',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),
    ('dd200000-0000-0000-0000-000000000002', 'e2000000-0000-0000-0000-000000000002',
     'b2000000-0000-0000-0000-000000000002', 18000.0000, 'POOL', 'BBPS-ROHAN-DEC25',
     'SUCCESS', '2025-12-20 07:00:00', '2025-12-20 07:11:00',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),
    ('dd200000-0000-0000-0000-000000000003', 'e2000000-0000-0000-0000-000000000003',
     'b2000000-0000-0000-0000-000000000002', 18750.0000, 'POOL', 'BBPS-ROHAN-JAN26',
     'SUCCESS', '2026-01-20 07:00:00', '2026-01-20 07:09:00',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),

    -- Priya's 3 paid transactions
    ('dd300000-0000-0000-0000-000000000001', 'e3000000-0000-0000-0000-000000000001',
     'b3000000-0000-0000-0000-000000000003', 29000.0000, 'POOL', 'BBPS-PRIYA-NOV25',
     'SUCCESS', '2025-11-28 07:00:00', '2025-11-28 07:15:00',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),
    ('dd300000-0000-0000-0000-000000000002', 'e3000000-0000-0000-0000-000000000002',
     'b3000000-0000-0000-0000-000000000003', 30000.0000, 'POOL', 'BBPS-PRIYA-DEC25',
     'SUCCESS', '2025-12-28 07:00:00', '2025-12-28 07:14:00',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system'),
    ('dd300000-0000-0000-0000-000000000003', 'e3000000-0000-0000-0000-000000000003',
     'b3000000-0000-0000-0000-000000000003', 31200.0000, 'POOL', 'BBPS-PRIYA-JAN26',
     'SUCCESS', '2026-01-28 07:00:00', '2026-01-28 07:13:00',
     CURRENT_TIMESTAMP, CURRENT_TIMESTAMP, 'system', 'system');
