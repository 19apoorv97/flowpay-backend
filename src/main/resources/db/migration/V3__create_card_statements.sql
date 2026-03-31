CREATE TABLE card_statements (
    id               VARCHAR(36)   NOT NULL PRIMARY KEY,
    card_id          VARCHAR(36)   NOT NULL,
    statement_month  VARCHAR(7)    NOT NULL,
    total_due        DECIMAL(19,4) NOT NULL,
    minimum_due      DECIMAL(19,4),
    total_spend      DECIMAL(19,4),
    statement_date   DATE,
    due_date         DATE          NOT NULL,
    payment_status   VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
    paid_at          TIMESTAMP,
    paid_from_pool   BOOLEAN       NOT NULL DEFAULT FALSE,
    created_at       TIMESTAMP,
    updated_at       TIMESTAMP,
    created_by       VARCHAR(255),
    updated_by       VARCHAR(255),
    CONSTRAINT fk_statements_card FOREIGN KEY (card_id) REFERENCES credit_cards(id)
);

CREATE INDEX idx_statements_card_id ON card_statements(card_id);
CREATE INDEX idx_statements_due_date ON card_statements(due_date);
CREATE INDEX idx_statements_payment_status ON card_statements(payment_status);
