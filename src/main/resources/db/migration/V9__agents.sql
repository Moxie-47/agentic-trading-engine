-- V9__agents.sql
-- Cognitive agent registry, per-mutation log, health log.

CREATE TABLE IF NOT EXISTS cognitive_agents (
    agent_id            VARCHAR(128) PRIMARY KEY,
    display_name        VARCHAR(256),
    agent_type          VARCHAR(64),
    reliability_score   DOUBLE PRECISION NOT NULL DEFAULT 0.5,
    health_status       VARCHAR(32) NOT NULL DEFAULT 'HEALTHY',
    total_mutations     BIGINT DEFAULT 0,
    correct_mutations   BIGINT DEFAULT 0,
    last_active         TIMESTAMPTZ,
    last_health_check   TIMESTAMPTZ,
    cooldown_until      TIMESTAMPTZ,
    is_enabled          BOOLEAN DEFAULT TRUE,
    config              JSONB DEFAULT '{}'
);

INSERT INTO cognitive_agents (agent_id, display_name, agent_type) VALUES
  ('market-regime-agent',    'Market Regime Agent',    'MARKET'),
  ('sector-strength-agent',  'Sector Strength Agent',  'SECTOR'),
  ('contradiction-agent',    'Contradiction Agent',    'CONTRADICTION'),
  ('volatility-agent',       'Volatility Agent',       'VOLATILITY'),
  ('liquidity-agent',        'Liquidity Agent',        'LIQUIDITY')
ON CONFLICT (agent_id) DO NOTHING;

CREATE TABLE IF NOT EXISTS agent_mutations (
    id              UUID NOT NULL DEFAULT gen_random_uuid(),
    agent_id        VARCHAR(128) NOT NULL,
    belief_type     VARCHAR(32) NOT NULL,
    belief_key      VARCHAR(128) NOT NULL,
    field_mutated   VARCHAR(64) NOT NULL,
    old_confidence  DOUBLE PRECISION,
    new_confidence  DOUBLE PRECISION,
    reasoning       TEXT,
    correlation_id  UUID,
    was_correct     BOOLEAN,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    PRIMARY KEY (id, created_at)
);
CREATE INDEX IF NOT EXISTS idx_agent_mut_agent ON agent_mutations(agent_id, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_agent_mut_key   ON agent_mutations(belief_key, created_at DESC);
SELECT create_hypertable('agent_mutations', 'created_at', if_not_exists => TRUE);

CREATE TABLE IF NOT EXISTS agent_health_log (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    agent_id    VARCHAR(128) NOT NULL,
    status      VARCHAR(32) NOT NULL,
    message     TEXT,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_agent_health_agent ON agent_health_log(agent_id, created_at DESC);
