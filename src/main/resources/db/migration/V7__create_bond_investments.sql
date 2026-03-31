CREATE TABLE bond_investments (
    id               VARCHAR(36)   NOT NULL PRIMARY KEY,
    bond_name        VARCHAR(200)  NOT NULL,
    issuer_name      VARCHAR(200)  NOT NULL,
    bond_ref         VARCHAR(100)  NOT NULL UNIQUE,
    invested_amount  DECIMAL(19,4) NOT NULL,
    interest_rate    DECIMAL(6,2)  NOT NULL,
    tenure_months    INT           NOT NULL DEFAULT 12,
    start_date       DATE          NOT NULL,
    maturity_date    DATE          NOT NULL,
    current_value    DECIMAL(19,4) NOT NULL,
    accrued_interest DECIMAL(19,4) NOT NULL DEFAULT 0.0000,
    status           VARCHAR(20)   NOT NULL DEFAULT 'ACTIVE',
    created_at       TIMESTAMP,
    updated_at       TIMESTAMP,
    created_by       VARCHAR(255),
    updated_by       VARCHAR(255)
);

CREATE INDEX idx_bonds_status ON bond_investments(status);
CREATE INDEX idx_bonds_maturity_date ON bond_investments(maturity_date);
