package com.agentic.trading;

import com.agentic.trading.candle.AggregationEngine;
import com.agentic.trading.kite.repository.RawTickRepository;
import com.agentic.trading.repository.CandleRepository;
import com.agentic.trading.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Smoke test: proves the app boots with real Postgres+Timescale + Redis, all 14
 * Flyway migrations run, schema validates, synthetic feed produces ticks, and the
 * 1m candle aggregator turns ticks into candles. Hypothesis/decision/paper-trade
 * flow is covered in dedicated ITs.
 */
class EndToEndSmokeIT extends AbstractIntegrationTest {

    @DynamicPropertySource
    static void enableSynthetic(DynamicPropertyRegistry r) {
        r.add("trading.synthetic-feed.enabled", () -> "true");
        r.add("trading.synthetic-feed.tick-interval-ms", () -> "100");
    }

    @Autowired private RawTickRepository rawTickRepo;
    @Autowired private CandleRepository candleRepo;
    @Autowired private AggregationEngine aggregationEngine;

    @Test
    void synthetic_feed_produces_ticks_and_candles() {
        await().atMost(Duration.ofSeconds(20))
            .pollInterval(Duration.ofMillis(500))
            .untilAsserted(() -> assertThat(rawTickRepo.count()).isPositive());

        // Wait for the clock to cross a minute boundary so the previous minute
        // has a full window of synthetic ticks for the aggregator to roll up.
        Instant start = Instant.now();
        Instant nextMinute = start.truncatedTo(ChronoUnit.MINUTES)
            .plus(Duration.ofMinutes(1));
        long waitMs = Math.max(0, Duration.between(start, nextMinute).toMillis()) + 2_000;
        try {
            Thread.sleep(waitMs);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }

        Instant minute = AggregationEngine.previousMinuteStart(Instant.now()
            .truncatedTo(ChronoUnit.SECONDS));
        int written = aggregationEngine.aggregateMinute(minute);

        assertThat(written)
            .as("aggregator should produce at least one 1m candle for minute " + minute)
            .isPositive();
        assertThat(candleRepo.count()).isPositive();
    }
}
