CREATE TABLE pool_ledger (
    id                  VARCHAR(36)   NOT NULL PRIMARY KEY,
    user_id             VARCHAR(36)   NOT NULL,
    card_statement_id   VARCHAR(36),
    deposit_amount      DECIMAL(19,4) NOT NULL,
    deposited_at        TIMESTAMP     NOT NULL,
    used_for_payment    BOOLEAN       NOT NULL DEFAULT FALSE,
    used_for_user_id    VARCHAR(36),
    used_at             TIMESTAMP,
    status              VARCHAR(20)   NOT NULL DEFAULT 'DEPOSITED',
    created_at          TIMESTAMP,
    updated_at          TIMESTAMP,
    created_by          VARCHAR(255),
    updated_by          VARCHAR(255),
    CONSTRAINT fk_ledger_user        FOREIGN KEY (user_id)           REFERENCES users(id),
    CONSTRAINT fk_ledger_statement   FOREIGN KEY (card_statement_id) REFERENCES card_statements(id),
    CONSTRAINT fk_ledger_used_for    FOREIGN KEY (used_for_user_id)  REFERENCES users(id)
);

CREATE INDEX idx_ledger_user_id ON pool_ledger(user_id);
CREATE INDEX idx_ledger_status ON pool_ledger(status);
CREATE INDEX idx_ledger_deposited_at ON pool_ledger(deposited_at);
