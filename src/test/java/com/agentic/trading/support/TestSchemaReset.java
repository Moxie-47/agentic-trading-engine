package com.agentic.trading.support;

import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

/**
 * Wipes test-generated data between tests. Does NOT touch seed tables that
 * migrations populate (sector_belief_states V5, market_belief_states V5,
 * belief_dependencies V8, cognitive_agents V9, source_credibility V11) —
 * tests can rely on those rows being present.
 *
 * TRUNCATE on a Timescale hypertable keeps the parent relation OID stable
 * (only chunks drop) so Hibernate's cached prepared statements stay valid.
 */
public final class TestSchemaReset {

    private TestSchemaReset() {}

    /**
     * Tables wiped before each test (hypertable parents + transactional tables).
     * Child tables (positions, hypothesis_history, search_results) listed before
     * their FK parents (trade_hypotheses, search_sessions) so Postgres can
     * acquire locks in a consistent order and avoid deadlocks.
     */
    private static final List<String> WIPE_TABLES = List.of(
        // hypertables — TRUNCATE drops chunks, parent OID stable
        "raw_ticks",
        "candles",
        "cognitive_events",
        "belief_mutation_log",
        "news_articles",
        "agent_mutations",
        "execution_decisions",
        "portfolio_snapshots",
        // FK children first
        "positions",
        "hypothesis_history",
        "search_results",
        // then parents
        "trade_hypotheses",
        "search_sessions",
        // remaining transactional tables (NOT seeded by Flyway)
        "daily_risk_stats",
        "news_impact_events",
        "propagation_events",
        "agent_health_log",
        "agent_performance",
        "signal_performance",
        "calibration_reports",
        "instability_events",
        "performance_records",
        "episodic_memory",
        "pattern_memory",
        "regime_memory",
        "ticker_belief_states",
        "belief_snapshots",
        "kite_sessions",
        "orders",
        "trading_signals",
        "market_events"
    );

    /** Reset V5-seeded belief tables to default values so mutations don't bleed. */
    private static final String RESET_MARKET_BELIEFS = """
        UPDATE market_belief_states SET
            bullish_confidence = 0.5, bearish_confidence = 0.5,
            volatility_confidence = 0.5, active_regime = 'UNKNOWN',
            nifty_trend = 'NEUTRAL', india_vix_level = NULL,
            fii_sentiment = 0.5, dii_sentiment = 0.5,
            last_mutation_reason = NULL, last_causation_event = NULL,
            confidence_version = 0, updated_at = NOW()
        """;

    private static final String RESET_SECTOR_BELIEFS = """
        UPDATE sector_belief_states SET
            momentum_confidence = 0.5, sentiment_confidence = 0.5,
            flow_direction = 'NEUTRAL', rotation_score = 0.0,
            contradiction_score = 0.0,
            last_mutation_reason = NULL, last_causation_event = NULL,
            confidence_version = 0, updated_at = NOW()
        """;

    public static void truncateAll(JdbcTemplate jdbc) {
        String joined = String.join(", ", WIPE_TABLES);
        // Retry on deadlock: background Redis stream consumers or cached Spring
        // contexts may hold row locks that conflict with TRUNCATE's AccessExclusive lock.
        for (int attempt = 1; attempt <= 3; attempt++) {
            try {
                jdbc.execute("TRUNCATE TABLE " + joined + " RESTART IDENTITY");
                jdbc.execute(RESET_MARKET_BELIEFS);
                jdbc.execute(RESET_SECTOR_BELIEFS);
                return;
            } catch (org.springframework.dao.PessimisticLockingFailureException e) {
                if (attempt == 3) throw e;
                try { Thread.sleep(50L * attempt); } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                }
            }
        }
    }
}
