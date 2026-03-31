CREATE TABLE users (
    id              VARCHAR(36)    NOT NULL PRIMARY KEY,
    name            VARCHAR(100)   NOT NULL,
    email           VARCHAR(255)   NOT NULL UNIQUE,
    phone           VARCHAR(15)    NOT NULL,
    password_hash   VARCHAR(255)   NOT NULL,
    role            VARCHAR(20)    NOT NULL DEFAULT 'USER',
    kyc_status      VARCHAR(20)    NOT NULL DEFAULT 'PENDING',
    mandate_status  VARCHAR(20)    NOT NULL DEFAULT 'NOT_SET',
    mandate_reference_id VARCHAR(100),
    wallet_balance  DECIMAL(19,4)  NOT NULL DEFAULT 0.0000,
    created_at      TIMESTAMP,
    updated_at      TIMESTAMP,
    created_by      VARCHAR(255),
    updated_by      VARCHAR(255)
);

CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_role ON users(role);
CREATE INDEX idx_users_mandate_status ON users(mandate_status);
