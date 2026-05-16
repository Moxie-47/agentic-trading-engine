-- V8__propagation_graph.sql
-- Belief dependency edges + propagation audit.

CREATE TABLE IF NOT EXISTS belief_dependencies (
    id                  BIGSERIAL PRIMARY KEY,
    source_type         VARCHAR(32) NOT NULL,
    source_key          VARCHAR(128) NOT NULL,
    target_type         VARCHAR(32) NOT NULL,
    target_key          VARCHAR(128) NOT NULL,
    dependency_type     VARCHAR(64) NOT NULL,
    propagation_weight  DOUBLE PRECISION NOT NULL DEFAULT 0.5,
    is_active           BOOLEAN DEFAULT TRUE,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (source_type, source_key, target_type, target_key)
);

INSERT INTO belief_dependencies
  (source_type, source_key, target_type, target_key, dependency_type, propagation_weight) VALUES
  ('SECTOR', 'IT',       'TICKER', 'TCS',        'SECTOR_TO_TICKER', 0.80),
  ('SECTOR', 'IT',       'TICKER', 'INFY',       'SECTOR_TO_TICKER', 0.80),
  ('SECTOR', 'IT',       'TICKER', 'WIPRO',      'SECTOR_TO_TICKER', 0.70),
  ('SECTOR', 'IT',       'TICKER', 'HCLTECH',    'SECTOR_TO_TICKER', 0.75),
  ('SECTOR', 'IT',       'TICKER', 'LTIM',       'SECTOR_TO_TICKER', 0.70),
  ('SECTOR', 'IT',       'TICKER', 'TECHM',      'SECTOR_TO_TICKER', 0.70),
  ('SECTOR', 'BANKING',  'TICKER', 'HDFCBANK',   'SECTOR_TO_TICKER', 0.85),
  ('SECTOR', 'BANKING',  'TICKER', 'ICICIBANK',  'SECTOR_TO_TICKER', 0.80),
  ('SECTOR', 'BANKING',  'TICKER', 'AXISBANK',   'SECTOR_TO_TICKER', 0.75),
  ('SECTOR', 'BANKING',  'TICKER', 'KOTAKBANK',  'SECTOR_TO_TICKER', 0.75),
  ('SECTOR', 'BANKING',  'TICKER', 'SBIN',       'SECTOR_TO_TICKER', 0.70),
  ('SECTOR', 'BANKING',  'TICKER', 'INDUSINDBK', 'SECTOR_TO_TICKER', 0.65),
  ('SECTOR', 'PHARMA',   'TICKER', 'SUNPHARMA',  'SECTOR_TO_TICKER', 0.80),
  ('SECTOR', 'PHARMA',   'TICKER', 'DIVISLAB',   'SECTOR_TO_TICKER', 0.70),
  ('SECTOR', 'PHARMA',   'TICKER', 'DRREDDY',    'SECTOR_TO_TICKER', 0.75),
  ('SECTOR', 'PHARMA',   'TICKER', 'CIPLA',      'SECTOR_TO_TICKER', 0.70),
  ('SECTOR', 'AUTO',     'TICKER', 'MARUTI',     'SECTOR_TO_TICKER', 0.80),
  ('SECTOR', 'AUTO',     'TICKER', 'TATAMOTORS', 'SECTOR_TO_TICKER', 0.75),
  ('SECTOR', 'AUTO',     'TICKER', 'EICHERMOT',  'SECTOR_TO_TICKER', 0.70),
  ('SECTOR', 'AUTO',     'TICKER', 'BAJAJ-AUTO', 'SECTOR_TO_TICKER', 0.70),
  ('SECTOR', 'AUTO',     'TICKER', 'HEROMOTOCO', 'SECTOR_TO_TICKER', 0.65),
  ('SECTOR', 'METAL',    'TICKER', 'TATASTEEL',  'SECTOR_TO_TICKER', 0.80),
  ('SECTOR', 'METAL',    'TICKER', 'JSWSTEEL',   'SECTOR_TO_TICKER', 0.75),
  ('SECTOR', 'METAL',    'TICKER', 'HINDALCO',   'SECTOR_TO_TICKER', 0.70),
  ('SECTOR', 'ENERGY',   'TICKER', 'RELIANCE',   'SECTOR_TO_TICKER', 0.70),
  ('SECTOR', 'ENERGY',   'TICKER', 'ONGC',       'SECTOR_TO_TICKER', 0.80),
  ('SECTOR', 'ENERGY',   'TICKER', 'BPCL',       'SECTOR_TO_TICKER', 0.75),
  ('SECTOR', 'FMCG',     'TICKER', 'HINDUNILVR', 'SECTOR_TO_TICKER', 0.80),
  ('SECTOR', 'FMCG',     'TICKER', 'ITC',        'SECTOR_TO_TICKER', 0.75),
  ('SECTOR', 'FMCG',     'TICKER', 'NESTLEIND',  'SECTOR_TO_TICKER', 0.70),
  ('SECTOR', 'FMCG',     'TICKER', 'BRITANNIA',  'SECTOR_TO_TICKER', 0.65),
  ('SECTOR', 'INFRA',    'TICKER', 'LT',         'SECTOR_TO_TICKER', 0.80),
  ('SECTOR', 'INFRA',    'TICKER', 'ULTRACEMCO', 'SECTOR_TO_TICKER', 0.65),
  ('MARKET', 'MARKET',   'SECTOR', 'IT',         'MARKET_TO_SECTOR', 0.60),
  ('MARKET', 'MARKET',   'SECTOR', 'BANKING',    'MARKET_TO_SECTOR', 0.65),
  ('MARKET', 'MARKET',   'SECTOR', 'PHARMA',     'MARKET_TO_SECTOR', 0.50),
  ('MARKET', 'MARKET',   'SECTOR', 'AUTO',       'MARKET_TO_SECTOR', 0.55),
  ('MARKET', 'MARKET',   'SECTOR', 'METAL',      'MARKET_TO_SECTOR', 0.55),
  ('MARKET', 'MARKET',   'SECTOR', 'ENERGY',     'MARKET_TO_SECTOR', 0.55),
  ('MARKET', 'MARKET',   'SECTOR', 'FMCG',       'MARKET_TO_SECTOR', 0.45),
  ('MARKET', 'MARKET',   'SECTOR', 'INFRA',      'MARKET_TO_SECTOR', 0.55),
  ('MARKET', 'MARKET',   'SECTOR', 'REALTY',     'MARKET_TO_SECTOR', 0.50)
ON CONFLICT (source_type, source_key, target_type, target_key) DO NOTHING;

CREATE TABLE IF NOT EXISTS propagation_events (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    trigger_event_id    UUID NOT NULL,
    trigger_belief_key  VARCHAR(128) NOT NULL,
    propagation_depth   INT NOT NULL,
    beliefs_affected    INT NOT NULL,
    correlation_id      UUID,
    duration_ms         BIGINT,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_propagation_events_trigger ON propagation_events(trigger_event_id);
CREATE INDEX IF NOT EXISTS idx_propagation_events_created ON propagation_events(created_at DESC);
