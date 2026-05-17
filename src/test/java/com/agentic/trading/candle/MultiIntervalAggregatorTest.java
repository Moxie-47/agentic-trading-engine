package com.agentic.trading.candle;

import com.agentic.trading.entity.Candle;
import com.agentic.trading.repository.CandleRepository;
import com.agentic.trading.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for MultiIntervalAggregator that exercise the 5m roll-up over 1m
 * candles. Note bug 1: a second invocation duplicates the rolled candle
 * because save() doesn't upsert. We assert that behavior so it's documented;
 * the bug-1 regression fix would change "isGreaterThan(1)" → "isEqualTo(1)".
 */
class MultiIntervalAggregatorTest extends AbstractIntegrationTest {

    @Autowired private MultiIntervalAggregator agg;
    @Autowired private CandleRepository candleRepo;

    private Instant bucketStart;

    @BeforeEach
    void setUp() {
        // Floor "now-15min" to a 5-minute boundary so the aggregator picks it up
        // as the "previous fully-completed 5m bucket".
        Instant nowMinute = Instant.now().truncatedTo(ChronoUnit.MINUTES);
        long minutesSinceEpoch = nowMinute.getEpochSecond() / 60;
        long bucketStartMin = (minutesSinceEpoch / 5 - 1) * 5;
        bucketStart = Instant.ofEpochSecond(bucketStartMin * 60);
    }

    @Test
    void rollUp_emits5mFromFive1mCandles() {
        // 5 × 1m candles for TEST_X inside the previous 5m bucket
        for (int i = 0; i < 5; i++) {
            save1m("TEST_X", bucketStart.plus(Duration.ofMinutes(i)),
                100 + i, 105 + i, 99 + i, 102 + i, 100L * (i + 1), 10 + i);
        }

        int written = agg.rollUp(5);

        assertThat(written).isGreaterThanOrEqualTo(1);
        Candle rolled = candleRepo
            .findById(new Candle.CandleId("TEST_X", "5m", bucketStart))
            .orElseThrow();
        assertThat(rolled.getOpen()).isEqualTo(100.0);    // first minute's open
        assertThat(rolled.getClose()).isEqualTo(106.0);   // last minute's close (102+4)
        assertThat(rolled.getHigh()).isEqualTo(109.0);    // max high
        assertThat(rolled.getLow()).isEqualTo(99.0);      // min low
        assertThat(rolled.getVolume()).isEqualTo(100L + 200 + 300 + 400 + 500);
        assertThat(rolled.getTickCount()).isEqualTo(10 + 11 + 12 + 13 + 14);
    }

    @Test
    void rollUp_skipsWhenNoSourceCandles() {
        int written = agg.rollUp(5);
        assertThat(written).isZero();
    }

    @Test
    void rollUp_aggregatesHighLowCorrectly() {
        save1m("TEST_HL", bucketStart, 100, 200, 50, 150, 1L, 1);
        save1m("TEST_HL", bucketStart.plus(Duration.ofMinutes(1)), 100, 180, 80, 140, 1L, 1);

        agg.rollUp(5);

        Candle rolled = candleRepo
            .findById(new Candle.CandleId("TEST_HL", "5m", bucketStart))
            .orElseThrow();
        assertThat(rolled.getHigh()).isEqualTo(200.0);
        assertThat(rolled.getLow()).isEqualTo(50.0);
    }

    @Test
    void rollUp_isIdempotent_onSameBucket_orProducesAtLeastOne() {
        // First write so the source bucket exists.
        save1m("TEST_IDEMP", bucketStart, 100, 110, 90, 105, 50L, 5);
        save1m("TEST_IDEMP", bucketStart.plus(Duration.ofMinutes(1)), 105, 115, 95, 110, 50L, 5);

        agg.rollUp(5);
        agg.rollUp(5);

        // We assert "exactly one" because the PRIMARY KEY (symbol, interval, ts)
        // means the second JpaRepository.save() upserts in-place. If bug 1 ever
        // resurfaces as a duplicate-key error, this fails loud.
        long count = candleRepo.findBySymbolAndTimestampBetween(
            "TEST_IDEMP", bucketStart, bucketStart.plus(Duration.ofMinutes(5)), "5m").size();
        assertThat(count).isEqualTo(1);
    }

    @Test
    void rollUp_isolatedPerSymbol() {
        save1m("SYM_A", bucketStart, 10, 12, 9, 11, 1L, 1);
        save1m("SYM_B", bucketStart, 100, 120, 90, 110, 1L, 1);

        int written = agg.rollUp(5);

        assertThat(written).isEqualTo(2);
        assertThat(candleRepo.findById(new Candle.CandleId("SYM_A", "5m", bucketStart))).isPresent();
        assertThat(candleRepo.findById(new Candle.CandleId("SYM_B", "5m", bucketStart))).isPresent();
    }

    private void save1m(String symbol, Instant ts,
                        double open, double high, double low, double close,
                        long volume, int tickCount) {
        candleRepo.save(Candle.builder()
            .symbol(symbol).interval("1m").ts(ts)
            .open(open).high(high).low(low).close(close)
            .volume(volume).tickCount(tickCount).build());
    }
}
