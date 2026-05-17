-- V15__open_position_unique.sql
-- Bug 4 fix: prevent two paper-trading entry evaluations from creating
-- two positions for the same hypothesis. Partial unique index on
-- hypothesis_id restricted to open states (ENTERING, ACTIVE).
-- The race in PaperTradingEngine.evaluateEntries() loses the check-then-insert
-- pattern under concurrency; this index makes the DB the source of truth.

CREATE UNIQUE INDEX IF NOT EXISTS ux_positions_open_hypothesis
    ON positions (hypothesis_id)
    WHERE state IN ('ENTERING', 'ACTIVE');
