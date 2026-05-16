-- V4__event_sourcing.sql
-- Immutable, append-only cognitive event store.

CREATE TABLE IF NOT EXISTS cognitive_events (
    id              UUID NOT NULL DEFAULT gen_random_uuid(),
    event_type      VARCHAR(128) NOT NULL,
    aggregate_id    VARCHAR(128) NOT NULL,
    aggregate_type  VARCHAR(64)  NOT NULL,
    payload         JSONB        NOT NULL,
    source_agent    VARCHAR(128),
    causation_id    UUID,
    correlation_id  UUID,
    version         BIGINT       NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    PRIMARY KEY (id, created_at)
);

CREATE INDEX IF NOT EXISTS idx_cognitive_events_aggregate   ON cognitive_events(aggregate_id, aggregate_type);
CREATE INDEX IF NOT EXISTS idx_cognitive_events_type        ON cognitive_events(event_type);
CREATE INDEX IF NOT EXISTS idx_cognitive_events_created     ON cognitive_events(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_cognitive_events_correlation ON cognitive_events(correlation_id);

SELECT create_hypertable('cognitive_events', 'created_at', if_not_exists => TRUE);
