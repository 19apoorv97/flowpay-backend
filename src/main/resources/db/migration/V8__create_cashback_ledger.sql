CREATE TABLE cashback_ledger (
    id                     VARCHAR(36)   NOT NULL PRIMARY KEY,
    user_id                VARCHAR(36)   NOT NULL,
    month                  VARCHAR(7)    NOT NULL,
    avg_pool_contribution  DECIMAL(19,4) NOT NULL,
    gross_bond_return_share DECIMAL(19,4) NOT NULL,
    platform_fee_deducted  DECIMAL(19,4) NOT NULL,
    net_cashback           DECIMAL(19,4) NOT NULL,
    credited_to_wallet     BOOLEAN       NOT NULL DEFAULT FALSE,
    credited_at            TIMESTAMP,
    created_at             TIMESTAMP,
    updated_at             TIMESTAMP,
    created_by             VARCHAR(255),
    updated_by             VARCHAR(255),
    CONSTRAINT fk_cashback_user FOREIGN KEY (user_id) REFERENCES users(id),
    CONSTRAINT uq_cashback_user_month UNIQUE (user_id, month)
);

CREATE INDEX idx_cashback_user_id ON cashback_ledger(user_id);
CREATE INDEX idx_cashback_month ON cashback_ledger(month);
