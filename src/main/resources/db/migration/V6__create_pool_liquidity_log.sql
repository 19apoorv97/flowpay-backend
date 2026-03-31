CREATE TABLE pool_liquidity_log (
    id               VARCHAR(36)   NOT NULL PRIMARY KEY,
    liquidity_ratio  DECIMAL(10,4) NOT NULL,
    liquid_balance   DECIMAL(19,4) NOT NULL,
    invested_balance DECIMAL(19,4) NOT NULL,
    total_corpus     DECIMAL(19,4) NOT NULL,
    pool_status      VARCHAR(10)   NOT NULL,
    recorded_at      TIMESTAMP     NOT NULL
);

CREATE INDEX idx_liquidity_log_recorded_at ON pool_liquidity_log(recorded_at);
