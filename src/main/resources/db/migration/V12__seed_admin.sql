-- Admin user: admin@flowpay.com / Admin@123
-- BCrypt hash (strength=12) of "Admin@123"
INSERT INTO users (id, name, email, phone, password_hash, role, kyc_status, mandate_status, wallet_balance, created_at, updated_at, created_by, updated_by)
VALUES (
    'a0000000-0000-0000-0000-000000000001',
    'FlowPay Admin',
    'admin@flowpay.com',
    '9999999999',
    '$2b$12$x70POPsLBXEV4EskCiapme4hlIdyJGPJjAT/eIjxjh0cIW7gdCyou',
    'ADMIN',
    'VERIFIED',
    'NOT_SET',
    0.0000,
    CURRENT_TIMESTAMP,
    CURRENT_TIMESTAMP,
    'system',
    'system'
);
