-- V12__execution.sql
-- Paper-trade positions, decisions, daily risk stats. position_state as
-- VARCHAR for Hibernate @Enumerated(EnumType.STRING).

CREATE TABLE IF NOT EXISTS positions (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    symbol              VARCHAR(32) NOT NULL,
    direction           VARCHAR(8) NOT NULL,
    quantity            INT NOT NULL,
    entry_price         DOUBLE PRECISION NOT NULL,
    current_price       DOUBLE PRECISION,
    stop_loss           DOUBLE PRECISION NOT NULL,
    target              DOUBLE PRECISION NOT NULL,
    exit_price          DOUBLE PRECISION,
    state               VARCHAR(16) NOT NULL DEFAULT 'ENTERING',
    hypothesis_id       UUID REFERENCES trade_hypotheses(id),
    unrealized_pnl      DOUBLE PRECISION DEFAULT 0.0,
    realized_pnl        DOUBLE PRECISION,
    capital_deployed    DOUBLE PRECISION NOT NULL,
    entry_confidence    DOUBLE PRECISION,
    exit_confidence     DOUBLE PRECISION,
    entry_reason        TEXT,
    exit_reason         TEXT,
    is_paper_trade      BOOLEAN NOT NULL DEFAULT TRUE,
    opened_at           TIMESTAMPTZ,
    closed_at           TIMESTAMPTZ,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_positions_symbol ON positions(symbol, state);
CREATE INDEX IF NOT EXISTS idx_positions_state  ON positions(state);

CREATE TABLE IF NOT EXISTS execution_decisions (
    id                  UUID NOT NULL DEFAULT gen_random_uuid(),
    decision_type       VARCHAR(32) NOT NULL,
    symbol              VARCHAR(32) NOT NULL,
    hypothesis_id       UUID,
    confidence          DOUBLE PRECISION,
    risk_score          DOUBLE PRECISION,
    reasoning           TEXT,
    blocking_reason     TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (id, created_at)
);
CREATE INDEX IF NOT EXISTS idx_exec_dec_symbol ON execution_decisions(symbol, created_at DESC);
SELECT create_hypertable('execution_decisions', 'created_at', if_not_exists => TRUE);

CREATE TABLE IF NOT EXISTS daily_risk_stats (
    trading_date        DATE PRIMARY KEY,
    realized_pnl        DOUBLE PRECISION DEFAULT 0.0,
    unrealized_pnl      DOUBLE PRECISION DEFAULT 0.0,
    max_drawdown        DOUBLE PRECISION DEFAULT 0.0,
    positions_opened    INT DEFAULT 0,
    positions_closed    INT DEFAULT 0,
    kill_switch_hit     BOOLEAN DEFAULT FALSE,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
