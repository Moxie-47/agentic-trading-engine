-- V13__portfolio.sql
-- Portfolio snapshots (hypertable) + daily performance records.

CREATE TABLE IF NOT EXISTS portfolio_snapshots (
    id                  UUID NOT NULL DEFAULT gen_random_uuid(),
    total_capital       DOUBLE PRECISION NOT NULL,
    deployed_capital    DOUBLE PRECISION NOT NULL DEFAULT 0.0,
    cash                DOUBLE PRECISION NOT NULL,
    unrealized_pnl      DOUBLE PRECISION DEFAULT 0.0,
    realized_pnl_today  DOUBLE PRECISION DEFAULT 0.0,
    sector_exposure     JSONB DEFAULT '{}',
    position_count      INT DEFAULT 0,
    sharpe_ratio_est    DOUBLE PRECISION,
    max_drawdown        DOUBLE PRECISION DEFAULT 0.0,
    win_rate            DOUBLE PRECISION DEFAULT 0.0,
    snapshot_at         TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (id, snapshot_at)
);
SELECT create_hypertable('portfolio_snapshots', 'snapshot_at', if_not_exists => TRUE);

CREATE TABLE IF NOT EXISTS performance_records (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    trading_date    DATE NOT NULL UNIQUE,
    realized_pnl    DOUBLE PRECISION NOT NULL,
    unrealized_pnl  DOUBLE PRECISION DEFAULT 0.0,
    trades_count    INT DEFAULT 0,
    win_count       INT DEFAULT 0,
    loss_count      INT DEFAULT 0,
    avg_win         DOUBLE PRECISION,
    avg_loss        DOUBLE PRECISION,
    profit_factor   DOUBLE PRECISION,
    max_drawdown    DOUBLE PRECISION,
    market_regime   VARCHAR(32),
    notes           TEXT
);
