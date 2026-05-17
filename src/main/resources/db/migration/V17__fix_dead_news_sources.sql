-- V17__fix_dead_news_sources.sql
-- Disable dead/broken RSS feeds to reduce log noise and wasted HTTP calls.

UPDATE news_sources SET is_active = false WHERE source_name IN (
    'reuters_india',     -- feeds.reuters.com DNS dead
    'zeebiz',            -- 403 on RSS feed itself
    'business_today',    -- Feedburner 404
    'financialexpress',  -- returns 0 entries
    'rbi_news'           -- not market-relevant RSS
);
