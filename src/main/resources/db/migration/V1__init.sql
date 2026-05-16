-- V1__init.sql
-- Foundation tables: market events, orders, trading signals.
-- TimescaleDB extension enabled here so subsequent migrations can use hypertables.

CREATE EXTENSION IF NOT EXISTS timescaledb;

-- Raw market events captured from various sources (ticks, snapshots, etc.)
CREATE TABLE IF NOT EXISTS market_events (
    id              BIGSERIAL PRIMARY KEY,
    event_type      VARCHAR(64) NOT NULL,
    symbol          VARCHAR(32),
    payload         JSONB NOT NULL,
    received_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_market_events_symbol_time ON market_events(symbol, received_at DESC);
CREATE INDEX IF NOT EXISTS idx_market_events_type        ON market_events(event_type);

-- Orders (paper or live) placed by the execution layer.
CREATE TABLE IF NOT EXISTS orders (
    id                  BIGSERIAL PRIMARY KEY,
    external_order_id   VARCHAR(64),
    symbol              VARCHAR(32) NOT NULL,
    side                VARCHAR(8)  NOT NULL,   -- BUY, SELL
    quantity            INTEGER     NOT NULL,
    price               DOUBLE PRECISION,
    status              VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    is_paper            BOOLEAN     NOT NULL DEFAULT TRUE,
    placed_at           TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    filled_at           TIMESTAMPTZ,
    notes               TEXT
);
CREATE INDEX IF NOT EXISTS idx_orders_symbol ON orders(symbol);
CREATE INDEX IF NOT EXISTS idx_orders_status ON orders(status);

-- Trading signals emitted by strategies (records reasoning before execution).
CREATE TABLE IF NOT EXISTS trading_signals (
    id              BIGSERIAL PRIMARY KEY,
    symbol          VARCHAR(32) NOT NULL,
    signal_type     VARCHAR(32) NOT NULL,   -- ENTRY_LONG, EXIT_LONG, etc.
    confidence      DOUBLE PRECISION,
    reason          TEXT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_trading_signals_symbol_time ON trading_signals(symbol, created_at DESC);
