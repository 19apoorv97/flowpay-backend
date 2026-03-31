CREATE TABLE mandate_pulls (
    id                  VARCHAR(36)   NOT NULL PRIMARY KEY,
    user_id             VARCHAR(36)   NOT NULL,
    card_statement_id   VARCHAR(36)   NOT NULL,
    pull_amount         DECIMAL(19,4) NOT NULL,
    scheduled_date      DATE          NOT NULL,
    status              VARCHAR(20)   NOT NULL DEFAULT 'SCHEDULED',
    nach_reference_id   VARCHAR(100),
    retry_count         INT           NOT NULL DEFAULT 0,
    executed_at         TIMESTAMP,
    created_at          TIMESTAMP,
    updated_at          TIMESTAMP,
    created_by          VARCHAR(255),
    updated_by          VARCHAR(255),
    CONSTRAINT fk_pull_user      FOREIGN KEY (user_id)           REFERENCES users(id),
    CONSTRAINT fk_pull_statement FOREIGN KEY (card_statement_id) REFERENCES card_statements(id)
);

CREATE INDEX idx_pulls_scheduled_date ON mandate_pulls(scheduled_date);
CREATE INDEX idx_pulls_status ON mandate_pulls(status);
CREATE INDEX idx_pulls_nach_ref ON mandate_pulls(nach_reference_id);
