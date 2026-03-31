CREATE TABLE payment_transactions (
    id                  VARCHAR(36)   NOT NULL PRIMARY KEY,
    card_statement_id   VARCHAR(36)   NOT NULL,
    user_id             VARCHAR(36)   NOT NULL,
    amount              DECIMAL(19,4) NOT NULL,
    payment_method      VARCHAR(20)   NOT NULL,
    bank_reference_id   VARCHAR(100),
    status              VARCHAR(20)   NOT NULL DEFAULT 'INITIATED',
    initiated_at        TIMESTAMP     NOT NULL,
    completed_at        TIMESTAMP,
    created_at          TIMESTAMP,
    updated_at          TIMESTAMP,
    created_by          VARCHAR(255),
    updated_by          VARCHAR(255),
    CONSTRAINT fk_tx_statement FOREIGN KEY (card_statement_id) REFERENCES card_statements(id),
    CONSTRAINT fk_tx_user      FOREIGN KEY (user_id)           REFERENCES users(id)
);

CREATE INDEX idx_tx_status ON payment_transactions(status);
CREATE INDEX idx_tx_user_id ON payment_transactions(user_id);
CREATE INDEX idx_tx_bank_ref ON payment_transactions(bank_reference_id);
