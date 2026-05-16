-- V2__kite_ingestion.sql
-- Zerodha Kite session storage and raw tick capture.

CREATE TABLE IF NOT EXISTS kite_sessions (
    id              BIGSERIAL PRIMARY KEY,
    user_id         VARCHAR(64),
    api_key         VARCHAR(64) NOT NULL,
    access_token    VARCHAR(256) NOT NULL,
    public_token    VARCHAR(256),
    refresh_token   VARCHAR(256),
    issued_at       TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    expires_at      TIMESTAMPTZ,
    is_active       BOOLEAN     NOT NULL DEFAULT TRUE
);
CREATE INDEX IF NOT EXISTS idx_kite_sessions_active ON kite_sessions(is_active, issued_at DESC);

-- Raw ticks (full-mode ticks from Kite Connect WebSocket).
-- Hypertable for time-series storage; auto-partitioned by ts.
CREATE TABLE IF NOT EXISTS raw_ticks (
    instrument_token    BIGINT      NOT NULL,
    symbol              VARCHAR(32),
    last_price          DOUBLE PRECISION,
    last_quantity       INTEGER,
    average_price       DOUBLE PRECISION,
    volume              BIGINT,
    buy_quantity        BIGINT,
    sell_quantity       BIGINT,
    ohlc_open           DOUBLE PRECISION,
    ohlc_high           DOUBLE PRECISION,
    ohlc_low            DOUBLE PRECISION,
    ohlc_close          DOUBLE PRECISION,
    change_pct          DOUBLE PRECISION,
    ts                  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    payload             JSONB
);
SELECT create_hypertable('raw_ticks', 'ts', if_not_exists => TRUE);
CREATE INDEX IF NOT EXISTS idx_raw_ticks_symbol_ts ON raw_ticks(symbol, ts DESC);
CREATE INDEX IF NOT EXISTS idx_raw_ticks_token_ts  ON raw_ticks(instrument_token, ts DESC);
