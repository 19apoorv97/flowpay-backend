CREATE TABLE pool_account (
    id               BIGINT        NOT NULL PRIMARY KEY,
    total_corpus     DECIMAL(19,4) NOT NULL DEFAULT 0.0000,
    liquid_balance   DECIMAL(19,4) NOT NULL DEFAULT 0.0000,
    invested_balance DECIMAL(19,4) NOT NULL DEFAULT 0.0000,
    liquidity_ratio  DECIMAL(10,4) NOT NULL DEFAULT 0.0000,
    status           VARCHAR(10)   NOT NULL DEFAULT 'GREEN',
    last_updated_at  TIMESTAMP
);

-- Singleton row: always id=1
INSERT INTO pool_account (id, total_corpus, liquid_balance, invested_balance, liquidity_ratio, status, last_updated_at)
VALUES (1, 0.0000, 0.0000, 0.0000, 0.0000, 'GREEN', CURRENT_TIMESTAMP);
