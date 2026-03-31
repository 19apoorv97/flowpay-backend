CREATE TABLE credit_cards (
    id                        VARCHAR(36)   NOT NULL PRIMARY KEY,
    user_id                   VARCHAR(36)   NOT NULL,
    bank_name                 VARCHAR(100)  NOT NULL,
    card_nickname             VARCHAR(100),
    last_4_digits             VARCHAR(4)    NOT NULL,
    billing_cycle_start_day   INT           NOT NULL,
    due_day_of_month          INT           NOT NULL,
    credit_limit              DECIMAL(19,4) NOT NULL DEFAULT 0.0000,
    current_outstanding       DECIMAL(19,4) NOT NULL DEFAULT 0.0000,
    last_statement_amount     DECIMAL(19,4) NOT NULL DEFAULT 0.0000,
    statement_fetch_method    VARCHAR(20)   NOT NULL DEFAULT 'MANUAL',
    is_active                 BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at                TIMESTAMP,
    updated_at                TIMESTAMP,
    created_by                VARCHAR(255),
    updated_by                VARCHAR(255),
    CONSTRAINT fk_cards_user FOREIGN KEY (user_id) REFERENCES users(id)
);

CREATE INDEX idx_cards_user_id ON credit_cards(user_id);
CREATE INDEX idx_cards_active ON credit_cards(is_active);
