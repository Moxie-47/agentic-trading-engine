-- V3__candles_hypertable.sql
-- Aggregated OHLCV candles per (symbol, interval). Hypertable for time-series storage.

CREATE TABLE IF NOT EXISTS candles (
    symbol      VARCHAR(32)      NOT NULL,
    interval    VARCHAR(8)       NOT NULL,   -- 1m, 5m, 15m, 1h, 1d
    ts          TIMESTAMPTZ      NOT NULL,
    open        DOUBLE PRECISION NOT NULL,
    high        DOUBLE PRECISION NOT NULL,
    low         DOUBLE PRECISION NOT NULL,
    close       DOUBLE PRECISION NOT NULL,
    volume      BIGINT           NOT NULL DEFAULT 0,
    tick_count  INTEGER          NOT NULL DEFAULT 0,
    PRIMARY KEY (symbol, interval, ts)
);
SELECT create_hypertable('candles', 'ts', if_not_exists => TRUE);
CREATE INDEX IF NOT EXISTS idx_candles_symbol_interval_ts ON candles(symbol, interval, ts DESC);
