-- V11__hypotheses.sql
-- Trade hypotheses + state history.
-- Use VARCHAR for hypothesis_state (Java enum mapped via @Enumerated(EnumType.STRING))
-- instead of PG ENUM to avoid Hibernate mapping complexity.

CREATE TABLE IF NOT EXISTS trade_hypotheses (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    symbol                  VARCHAR(32) NOT NULL,
    direction               VARCHAR(8) NOT NULL,
    confidence              DOUBLE PRECISION NOT NULL,
    expected_move_pct       DOUBLE PRECISION,
    contradiction_score     DOUBLE PRECISION DEFAULT 0.0,
    state                   VARCHAR(16) NOT NULL DEFAULT 'CREATED',
    supporting_beliefs      JSONB DEFAULT '[]',
    invalidating_signals    JSONB DEFAULT '[]',
    entry_price_hint        DOUBLE PRECISION,
    stop_loss_hint          DOUBLE PRECISION,
    target_hint             DOUBLE PRECISION,
    expected_horizon        VARCHAR(16) DEFAULT '2h',
    creation_reason         TEXT,
    last_reevaluation_at    TIMESTAMPTZ,
    invalidation_reason     TEXT,
    confidence_version      BIGINT DEFAULT 0,
    created_at              TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_hypotheses_symbol  ON trade_hypotheses(symbol, state);
CREATE INDEX IF NOT EXISTS idx_hypotheses_state   ON trade_hypotheses(state, confidence DESC);
CREATE INDEX IF NOT EXISTS idx_hypotheses_created ON trade_hypotheses(created_at DESC);

CREATE TABLE IF NOT EXISTS hypothesis_history (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    hypothesis_id       UUID REFERENCES trade_hypotheses(id),
    state_from          VARCHAR(16),
    state_to            VARCHAR(16),
    confidence_before   DOUBLE PRECISION,
    confidence_after    DOUBLE PRECISION,
    trigger_event_id    UUID,
    reason              TEXT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_hyp_hist_id ON hypothesis_history(hypothesis_id, created_at DESC);
