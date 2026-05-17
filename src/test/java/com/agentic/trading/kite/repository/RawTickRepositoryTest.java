package com.agentic.trading.kite.repository;

import com.agentic.trading.kite.entity.RawTick;
import com.agentic.trading.support.AbstractDataJpaTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Data JPA slice for RawTickRepository. Each test reserves a unique
 * instrument-token range and a unique symbol-prefix so prior runs (the
 * docker-compose Postgres is reused across runs and @DataJpaTest's
 * default rollback does not reliably reach a TimescaleDB hypertable)
 * cannot influence assertions.
 */
class RawTickRepositoryTest extends AbstractDataJpaTest {

    // Per-JVM token sequence — avoids collision with previously-persisted ticks.
    private static final AtomicLong TOKEN_SEQ =
        new AtomicLong(900_000_000L + (System.nanoTime() & 0xFFFFL));

    @Autowired private RawTickRepository repo;
    private long uniqueToken;
    private String uniqueSymbol;
    private Instant uniqueBase;

    @BeforeEach
    void freshIds() {
        long n = TOKEN_SEQ.getAndIncrement();
        uniqueToken = n;
        uniqueSymbol = "RTR_" + n;
        // A timestamp far in the past so it can't possibly overlap real ticks.
        uniqueBase = Instant.parse("2020-01-01T00:00:00Z").plus(Duration.ofMillis(n));
    }

    @Test
    void save_andFindByCompositeKey_roundTripsAllFields() {
        RawTick t = RawTick.builder()
            .instrumentToken(uniqueToken).ts(uniqueBase).symbol(uniqueSymbol)
            .lastPrice(2500.5).lastQuantity(10).averagePrice(2499.0)
            .volume(1000L).buyQuantity(50L).sellQuantity(50L)
            .ohlcOpen(2490.0).ohlcHigh(2510.0).ohlcLow(2480.0).ohlcClose(2500.0)
            .changePct(0.4).build();
        repo.save(t);

        RawTick found = repo.findById(new RawTick.RawTickId(uniqueToken, uniqueBase)).orElseThrow();
        assertThat(found.getSymbol()).isEqualTo(uniqueSymbol);
        assertThat(found.getLastPrice()).isEqualTo(2500.5);
        assertThat(found.getVolume()).isEqualTo(1000L);
    }

    @Test
    void findBySymbolBetween_filtersByWindowAndOrders() {
        saveTick(uniqueToken, uniqueBase.minus(Duration.ofMinutes(5)), uniqueSymbol, 2500.0);
        saveTick(uniqueToken, uniqueBase.minus(Duration.ofMinutes(2)), uniqueSymbol, 2510.0);
        saveTick(uniqueToken, uniqueBase.minus(Duration.ofMinutes(1)), uniqueSymbol, 2520.0);
        saveTick(uniqueToken + 1, uniqueBase.minus(Duration.ofMinutes(2)), uniqueSymbol + "_OTHER", 1800.0);

        List<RawTick> in = repo.findBySymbolBetween(
            uniqueSymbol,
            uniqueBase.minus(Duration.ofMinutes(3)),
            uniqueBase);

        assertThat(in).hasSize(2);
        assertThat(in.get(0).getTs()).isBefore(in.get(1).getTs());
        assertThat(in).extracting(RawTick::getLastPrice).containsExactly(2510.0, 2520.0);
    }

    @Test
    void findLatestBySymbol_returnsMostRecent() {
        saveTick(uniqueToken, uniqueBase.minus(Duration.ofMinutes(3)), uniqueSymbol, 4000.0);
        saveTick(uniqueToken, uniqueBase.minus(Duration.ofMinutes(1)), uniqueSymbol, 4100.0);
        saveTick(uniqueToken, uniqueBase.minus(Duration.ofMinutes(2)), uniqueSymbol, 4050.0);

        RawTick latest = repo.findLatestBySymbol(uniqueSymbol).orElseThrow();

        assertThat(latest.getLastPrice()).isEqualTo(4100.0);
    }

    @Test
    void findLatestBySymbol_emptyWhenSymbolUnknown() {
        assertThat(repo.findLatestBySymbol("DOES_NOT_EXIST_" + uniqueToken)).isEmpty();
    }

    @Test
    void findByTimestampBetween_returnsRowsInWindow() {
        saveTick(uniqueToken,     uniqueBase.minus(Duration.ofMinutes(2)), uniqueSymbol + "_A", 100.0);
        saveTick(uniqueToken + 1, uniqueBase.minus(Duration.ofMinutes(2)), uniqueSymbol + "_B", 200.0);

        List<RawTick> in = repo.findByTimestampBetween(
            uniqueBase.minus(Duration.ofMinutes(3)),
            uniqueBase.minus(Duration.ofMinutes(1)));

        // The window may also contain prior test rows from concurrent fixtures —
        // but at minimum it must contain the two ticks we just inserted.
        assertThat(in).extracting(RawTick::getSymbol)
            .contains(uniqueSymbol + "_A", uniqueSymbol + "_B");
    }

    @Test
    void findByTimestampBetween_emptyForBoundaryWindow() {
        saveTick(uniqueToken, uniqueBase, uniqueSymbol, 100.0);
        Instant past = Instant.parse("1970-01-02T00:00:00Z");

        List<RawTick> in = repo.findByTimestampBetween(past, past.plus(Duration.ofMinutes(1)));

        assertThat(in).isEmpty();
    }

    private void saveTick(long token, Instant ts, String symbol, double price) {
        repo.save(RawTick.builder()
            .instrumentToken(token).ts(ts).symbol(symbol)
            .lastPrice(price).lastQuantity(1).volume(0L)
            .build());
    }
}
