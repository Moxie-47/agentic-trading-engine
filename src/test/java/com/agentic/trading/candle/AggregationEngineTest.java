package com.agentic.trading.candle;

import com.agentic.trading.entity.Candle;
import com.agentic.trading.kite.entity.RawTick;
import com.agentic.trading.kite.repository.RawTickRepository;
import com.agentic.trading.repository.CandleRepository;
import com.agentic.trading.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

/**
 * Aggregation engine unit tests against real Postgres+TimescaleDB. The engine
 * scans ticks for a minute window and builds one candle per symbol.
 */
class AggregationEngineTest extends AbstractIntegrationTest {

    @Autowired private RawTickRepository rawTickRepo;
    @Autowired private CandleRepository candleRepo;
    @Autowired private AggregationEngine engine;

    private Instant minute;

    @BeforeEach
    void truncatedMinute() {
        // Use a minute well in the past so it won't collide with the scheduler.
        minute = Instant.now().truncatedTo(ChronoUnit.MINUTES).minus(Duration.ofMinutes(10));
    }

    @Test
    void aggregateMinute_buildsOhlcvFromTicks() {
        // 3 ticks at 0s, 30s, 59s within the minute
        saveTick(1L, minute,                       "TEST_A", 100.0, 10);
        saveTick(1L, minute.plus(Duration.ofSeconds(30)), "TEST_A", 105.0, 20);
        saveTick(1L, minute.plus(Duration.ofSeconds(59)), "TEST_A", 102.0, 5);

        int written = engine.aggregateMinute(minute);

        assertThat(written).isEqualTo(1);
        Candle c = candleRepo.findById(new Candle.CandleId("TEST_A", "1m", minute)).orElseThrow();
        assertThat(c.getOpen()).isEqualTo(100.0);
        assertThat(c.getClose()).isEqualTo(102.0);
        assertThat(c.getHigh()).isEqualTo(105.0);
        assertThat(c.getLow()).isEqualTo(100.0);
        assertThat(c.getVolume()).isEqualTo(35L);
        assertThat(c.getTickCount()).isEqualTo(3);
    }

    @Test
    void aggregateMinute_returnsZeroWhenNoTicks() {
        int written = engine.aggregateMinute(minute);

        assertThat(written).isZero();
    }

    @Test
    void aggregateMinute_buildsOneCandlePerSymbol() {
        saveTick(1L, minute, "TEST_A", 100.0, 10);
        saveTick(1L, minute.plus(Duration.ofSeconds(45)), "TEST_A", 110.0, 5);
        saveTick(2L, minute, "TEST_B", 50.0, 8);
        saveTick(2L, minute.plus(Duration.ofSeconds(30)), "TEST_B", 49.0, 2);

        int written = engine.aggregateMinute(minute);

        assertThat(written).isEqualTo(2);
        Candle a = candleRepo.findById(new Candle.CandleId("TEST_A", "1m", minute)).orElseThrow();
        Candle b = candleRepo.findById(new Candle.CandleId("TEST_B", "1m", minute)).orElseThrow();
        assertThat(a.getClose()).isCloseTo(110.0, within(0.001));
        assertThat(b.getClose()).isCloseTo(49.0, within(0.001));
    }

    @Test
    void aggregateMinute_filtersOutTicksWithNullPriceOrSymbol() {
        saveTick(1L, minute, "TEST_A", 100.0, 1);
        // null symbol or null price: the engine filters these out
        rawTickRepo.save(RawTick.builder()
            .instrumentToken(99L).ts(minute.plus(Duration.ofSeconds(10)))
            .symbol(null).lastPrice(100.0).lastQuantity(1).volume(0L).build());
        rawTickRepo.save(RawTick.builder()
            .instrumentToken(98L).ts(minute.plus(Duration.ofSeconds(15)))
            .symbol("TEST_B").lastPrice(null).lastQuantity(1).volume(0L).build());

        int written = engine.aggregateMinute(minute);

        assertThat(written).isEqualTo(1);
        assertThat(candleRepo.findById(new Candle.CandleId("TEST_A", "1m", minute))).isPresent();
    }

    @Test
    void aggregateMinute_excludesTicksAtMinuteBoundary() {
        // tick at minute+60s belongs to the next minute, must be excluded
        saveTick(1L, minute, "TEST_A", 100.0, 10);
        saveTick(1L, minute.plus(Duration.ofSeconds(60)), "TEST_A", 999.0, 99);

        engine.aggregateMinute(minute);

        Candle c = candleRepo.findById(new Candle.CandleId("TEST_A", "1m", minute)).orElseThrow();
        assertThat(c.getHigh()).isEqualTo(100.0);
        assertThat(c.getTickCount()).isEqualTo(1);
    }

    @Test
    void previousMinuteStart_truncatesAndSubtractsOneMinute() {
        Instant now = Instant.parse("2026-05-17T10:32:42Z");
        Instant prev = AggregationEngine.previousMinuteStart(now);

        assertThat(prev).isEqualTo(Instant.parse("2026-05-17T10:31:00Z"));
    }

    private void saveTick(long token, Instant ts, String symbol, double price, int qty) {
        rawTickRepo.save(RawTick.builder()
            .instrumentToken(token).ts(ts).symbol(symbol)
            .lastPrice(price).lastQuantity(qty).volume(0L).build());
    }
}
