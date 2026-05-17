-- V16__more_news_sources.sql
-- Add more working RSS feeds for Indian equity markets.
-- MoneyControl and Business Standard block server-side requests (403).

INSERT INTO news_sources (source_name, rss_url, source_type, reliability_score) VALUES
  ('ndtv_profit',     'https://feeds.feedburner.com/ndtvprofit-latest',                     'RSS', 0.68),
  ('reuters_india',   'https://feeds.reuters.com/reuters/INbusinessNews',                   'RSS', 0.82),
  ('hindu_business',  'https://www.thehindubusinessline.com/markets/feeder/default.rss',    'RSS', 0.70),
  ('zeebiz',          'https://www.zeebiz.com/rss/markets.xml',                             'RSS', 0.60),
  ('financialexpress','https://www.financialexpress.com/market/feed/',                      'RSS', 0.68),
  ('business_today',  'https://feeds.feedburner.com/businesstoday/markets',                 'RSS', 0.65)
ON CONFLICT (source_name) DO NOTHING;

-- Fix ET feed — the .cms URL sometimes 404s; try the Feedburner mirror.
UPDATE news_sources
   SET rss_url = 'https://economictimes.indiatimes.com/markets/rssfeeds/1977021501.cms'
 WHERE source_name = 'economictimes'
   AND rss_url = 'https://economictimes.indiatimes.com/markets/rss.cms';
