-- V14__metacognition.sql
-- Per-agent daily performance, signal performance, calibration reports,
-- instability events.

CREATE TABLE IF NOT EXISTS agent_performance (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    agent_id                 VARCHAR(128) NOT NULL,
    evaluation_date          DATE NOT NULL,
    market_regime            VARCHAR(32),
    mutations_made           INT DEFAULT 0,
    correctly_directional    INT DEFAULT 0,
    incorrectly_directional  INT DEFAULT 0,
    prediction_accuracy      DOUBLE PRECISION,
    avg_confidence_at_mutation DOUBLE PRECISION,
    avg_outcome_confidence   DOUBLE PRECISION,
    calibration_error        DOUBLE PRECISION,
    regime_effectiveness     DOUBLE PRECISION,
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE UNIQUE INDEX IF NOT EXISTS idx_agent_perf_unique
    ON agent_performance(agent_id, evaluation_date, market_regime);

CREATE TABLE IF NOT EXISTS signal_performance (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    signal_type              VARCHAR(128) NOT NULL,
    market_regime            VARCHAR(32),
    accuracy                 DOUBLE PRECISION,
    sample_count             INT DEFAULT 0,
    avg_follow_through_pct   DOUBLE PRECISION,
    evaluation_date          DATE NOT NULL,
    updated_at               TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS calibration_reports (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    report_date              DATE NOT NULL,
    overall_calibration      DOUBLE PRECISION,
    overconfident_agents     TEXT[],
    underconfident_agents    TEXT[],
    unstable_beliefs         JSONB,
    recommended_adjustments  JSONB,
    created_at               TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS instability_events (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    instability_type         VARCHAR(64) NOT NULL,
    affected_beliefs         TEXT[],
    amplitude                DOUBLE PRECISION,
    duration_minutes         INT,
    detected_at              TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_instability_type ON instability_events(instability_type, detected_at DESC);
