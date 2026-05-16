-- V5__belief_states.sql
-- Current belief states (mutable, always latest) + append-only mutation log.

CREATE TABLE IF NOT EXISTS market_belief_states (
    id                    BIGSERIAL PRIMARY KEY,
    bullish_confidence    DOUBLE PRECISION NOT NULL DEFAULT 0.5,
    bearish_confidence    DOUBLE PRECISION NOT NULL DEFAULT 0.5,
    volatility_confidence DOUBLE PRECISION NOT NULL DEFAULT 0.5,
    active_regime         VARCHAR(32) NOT NULL DEFAULT 'UNKNOWN',
    nifty_trend           VARCHAR(16) NOT NULL DEFAULT 'NEUTRAL',
    india_vix_level       DOUBLE PRECISION,
    fii_sentiment         DOUBLE PRECISION DEFAULT 0.5,
    dii_sentiment         DOUBLE PRECISION DEFAULT 0.5,
    last_mutation_reason  TEXT,
    last_causation_event  UUID,
    confidence_version    BIGINT NOT NULL DEFAULT 0,
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
INSERT INTO market_belief_states DEFAULT VALUES;

CREATE TABLE IF NOT EXISTS sector_belief_states (
    id                    BIGSERIAL PRIMARY KEY,
    sector_name           VARCHAR(64) UNIQUE NOT NULL,
    momentum_confidence   DOUBLE PRECISION NOT NULL DEFAULT 0.5,
    sentiment_confidence  DOUBLE PRECISION NOT NULL DEFAULT 0.5,
    flow_direction        VARCHAR(16) NOT NULL DEFAULT 'NEUTRAL',
    rotation_score        DOUBLE PRECISION DEFAULT 0.0,
    contradiction_score   DOUBLE PRECISION DEFAULT 0.0,
    last_mutation_reason  TEXT,
    last_causation_event  UUID,
    confidence_version    BIGINT NOT NULL DEFAULT 0,
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
INSERT INTO sector_belief_states (sector_name) VALUES
  ('IT'),('BANKING'),('PHARMA'),('AUTO'),('INFRA'),
  ('ENERGY'),('FMCG'),('METAL'),('REALTY');

CREATE TABLE IF NOT EXISTS ticker_belief_states (
    id                    BIGSERIAL PRIMARY KEY,
    symbol                VARCHAR(32) UNIQUE NOT NULL,
    sector_name           VARCHAR(64),
    bullish_confidence    DOUBLE PRECISION NOT NULL DEFAULT 0.5,
    bearish_confidence    DOUBLE PRECISION NOT NULL DEFAULT 0.5,
    volume_confidence     DOUBLE PRECISION DEFAULT 0.5,
    news_sentiment        DOUBLE PRECISION DEFAULT 0.5,
    contradiction_score   DOUBLE PRECISION DEFAULT 0.0,
    supporting_beliefs    JSONB DEFAULT '[]',
    invalidating_beliefs  JSONB DEFAULT '[]',
    last_mutation_reason  TEXT,
    last_causation_event  UUID,
    confidence_version    BIGINT NOT NULL DEFAULT 0,
    updated_at            TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS belief_mutation_log (
    id                UUID NOT NULL DEFAULT gen_random_uuid(),
    belief_type       VARCHAR(32) NOT NULL,
    belief_key        VARCHAR(128) NOT NULL,
    field_mutated     VARCHAR(64) NOT NULL,
    old_value         DOUBLE PRECISION,
    new_value         DOUBLE PRECISION,
    mutation_delta    DOUBLE PRECISION,
    mutation_source   VARCHAR(128) NOT NULL,
    causation_event   UUID,
    correlation_id    UUID,
    reasoning         TEXT,
    created_at        TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (id, created_at)
);
CREATE INDEX IF NOT EXISTS idx_belief_mut_log_key_field ON belief_mutation_log(belief_key, field_mutated, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_belief_mut_log_source    ON belief_mutation_log(mutation_source);
SELECT create_hypertable('belief_mutation_log', 'created_at', if_not_exists => TRUE);

CREATE TABLE IF NOT EXISTS belief_snapshots (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    snapshot_type VARCHAR(32) NOT NULL,
    payload       JSONB NOT NULL,
    event_version BIGINT NOT NULL,
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_belief_snapshots_type ON belief_snapshots(snapshot_type, created_at DESC);
