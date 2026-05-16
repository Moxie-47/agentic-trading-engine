-- V10__intelligence.sql
-- Search sessions, results, and source credibility tracking.

CREATE TABLE IF NOT EXISTS search_sessions (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    trigger_type             VARCHAR(64) NOT NULL,
    trigger_context          VARCHAR(128),
    query_used               TEXT NOT NULL,
    results_count            INT,
    useful_results           INT,
    belief_mutations_caused  INT DEFAULT 0,
    duration_ms              BIGINT,
    created_at               TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_search_sessions_created ON search_sessions(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_search_sessions_trigger ON search_sessions(trigger_type);

CREATE TABLE IF NOT EXISTS search_results (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    session_id      UUID REFERENCES search_sessions(id),
    url             VARCHAR(1024),
    title           TEXT,
    snippet         TEXT,
    scraped_content TEXT,
    relevance_score DOUBLE PRECISION,
    noise_score     DOUBLE PRECISION,
    tickers_found   TEXT[] DEFAULT '{}',
    sentiment_score DOUBLE PRECISION,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_search_results_session ON search_results(session_id);

CREATE TABLE IF NOT EXISTS source_credibility (
    domain_name         VARCHAR(256) PRIMARY KEY,
    credibility_score   DOUBLE PRECISION NOT NULL DEFAULT 0.5,
    financial_relevance DOUBLE PRECISION NOT NULL DEFAULT 0.5,
    noise_rate          DOUBLE PRECISION NOT NULL DEFAULT 0.5,
    searches_referenced INT DEFAULT 0,
    useful_results      INT DEFAULT 0,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO source_credibility (domain_name, credibility_score, financial_relevance) VALUES
  ('moneycontrol.com',              0.75, 0.90),
  ('economictimes.indiatimes.com',  0.78, 0.92),
  ('livemint.com',                  0.76, 0.88),
  ('rbi.org.in',                    0.99, 0.95),
  ('nseindia.com',                  0.99, 1.00),
  ('bseindia.com',                  0.99, 1.00),
  ('business-standard.com',         0.75, 0.85),
  ('reuters.com',                   0.82, 0.70),
  ('bloomberg.com',                 0.85, 0.75),
  ('ndtv.com',                      0.55, 0.50),
  ('twitter.com',                   0.20, 0.30)
ON CONFLICT (domain_name) DO NOTHING;
