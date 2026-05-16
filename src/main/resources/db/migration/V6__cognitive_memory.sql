-- V6__cognitive_memory.sql
-- Episodic, pattern, and regime memory.

CREATE TABLE IF NOT EXISTS episodic_memory (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    memory_type       VARCHAR(64) NOT NULL,
    title             VARCHAR(256),
    summary           TEXT,
    payload           JSONB NOT NULL,
    market_regime     VARCHAR(32),
    trading_session   DATE,
    importance_score  DOUBLE PRECISION DEFAULT 0.5,
    recall_count      INT DEFAULT 0,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_episodic_memory_regime ON episodic_memory(market_regime, importance_score DESC);
CREATE INDEX IF NOT EXISTS idx_episodic_memory_type   ON episodic_memory(memory_type, created_at DESC);

CREATE TABLE IF NOT EXISTS pattern_memory (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    pattern_name        VARCHAR(128) UNIQUE NOT NULL,
    pattern_type        VARCHAR(64) NOT NULL,
    trigger_conditions  JSONB NOT NULL,
    expected_outcome    JSONB NOT NULL,
    observed_count      INT DEFAULT 0,
    success_count       INT DEFAULT 0,
    accuracy            DOUBLE PRECISION DEFAULT 0.0,
    last_seen           TIMESTAMPTZ,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS regime_memory (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    regime_type         VARCHAR(32) NOT NULL,
    start_date          DATE NOT NULL,
    end_date            DATE,
    key_characteristics JSONB,
    effective_strategies JSONB,
    ineffective_signals  JSONB,
    avg_volatility       DOUBLE PRECISION,
    created_at           TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
