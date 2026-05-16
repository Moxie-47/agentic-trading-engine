-- V7__news_layer.sql
-- News sources, articles (hypertable), and per-impact events.
-- UNIQUE on url / content_hash removed because hypertables require partition
-- column inclusion. Uniqueness enforced by NewsDeduplicationService instead.

CREATE TABLE IF NOT EXISTS news_sources (
    id                  BIGSERIAL PRIMARY KEY,
    source_name         VARCHAR(128) UNIQUE NOT NULL,
    source_url          VARCHAR(512),
    rss_url             VARCHAR(512),
    source_type         VARCHAR(32) NOT NULL DEFAULT 'RSS',
    reliability_score   DOUBLE PRECISION NOT NULL DEFAULT 0.5,
    predictive_score    DOUBLE PRECISION NOT NULL DEFAULT 0.5,
    noise_score         DOUBLE PRECISION NOT NULL DEFAULT 0.5,
    articles_indexed    INT DEFAULT 0,
    is_active           BOOLEAN DEFAULT TRUE,
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

INSERT INTO news_sources (source_name, rss_url, source_type, reliability_score) VALUES
  ('moneycontrol',        'https://www.moneycontrol.com/rss/latestnews.xml',                 'RSS', 0.70),
  ('economictimes',       'https://economictimes.indiatimes.com/markets/rss.cms',            'RSS', 0.75),
  ('livemint',            'https://www.livemint.com/rss/markets',                            'RSS', 0.72),
  ('nse_announcements',   'https://www.nseindia.com/api/corporate-announcements',            'API', 0.95),
  ('rbi_news',            'https://www.rbi.org.in/scripts/rss.aspx',                         'RSS', 0.98),
  ('business_standard',   'https://www.business-standard.com/rss/markets-106.rss',           'RSS', 0.73)
ON CONFLICT (source_name) DO NOTHING;

CREATE TABLE IF NOT EXISTS news_articles (
    id                  UUID NOT NULL DEFAULT gen_random_uuid(),
    source_name         VARCHAR(128) NOT NULL,
    title               VARCHAR(512) NOT NULL,
    content             TEXT,
    summary             TEXT,
    url                 VARCHAR(1024) NOT NULL,
    content_hash        VARCHAR(64),
    published_at        TIMESTAMPTZ,
    scraped_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    tickers_mentioned   TEXT[] DEFAULT '{}',
    sectors_mentioned   TEXT[] DEFAULT '{}',
    sentiment_score     DOUBLE PRECISION,
    relevance_score     DOUBLE PRECISION,
    event_type          VARCHAR(64),
    is_processed        BOOLEAN DEFAULT FALSE,
    processing_errors   TEXT,
    PRIMARY KEY (id, scraped_at)
);
CREATE INDEX IF NOT EXISTS idx_news_url           ON news_articles(url);
CREATE INDEX IF NOT EXISTS idx_news_hash          ON news_articles(content_hash);
CREATE INDEX IF NOT EXISTS idx_news_tickers       ON news_articles USING GIN(tickers_mentioned);
CREATE INDEX IF NOT EXISTS idx_news_sectors       ON news_articles USING GIN(sectors_mentioned);
CREATE INDEX IF NOT EXISTS idx_news_published     ON news_articles(published_at DESC);
CREATE INDEX IF NOT EXISTS idx_news_processed     ON news_articles(is_processed, published_at DESC);
SELECT create_hypertable('news_articles', 'scraped_at', if_not_exists => TRUE);

CREATE TABLE IF NOT EXISTS news_impact_events (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    article_id          UUID,
    ticker              VARCHAR(32),
    sector              VARCHAR(64),
    impact_score        DOUBLE PRECISION NOT NULL,
    confidence          DOUBLE PRECISION NOT NULL,
    event_type          VARCHAR(64),
    expected_horizon    VARCHAR(16) DEFAULT '1d',
    causation_event_id  UUID,
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW()
);
CREATE INDEX IF NOT EXISTS idx_news_impact_ticker ON news_impact_events(ticker, created_at DESC);
CREATE INDEX IF NOT EXISTS idx_news_impact_sector ON news_impact_events(sector, created_at DESC);
