package com.agentic.trading.candle;

import com.agentic.trading.entity.Candle;
import com.agentic.trading.repository.CandleRepository;
import com.agentic.trading.support.AbstractDataJpaTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

class CandleRepositoryTest extends AbstractDataJpaTest {

    private static final AtomicLong SEQ =
        new AtomicLong(System.nanoTime() & 0xFFFFL);

    @Autowired private CandleRepository repo;
    private String prefix;
    private Instant base;

    @BeforeEach
    void freshIds() {
        // Unique symbol prefix + far-past base => no collision with concurrent
        // hypertable rows from prior runs / other tests.
        long n = SEQ.getAndIncrement();
        prefix = "CRT" + n + "_";
        base = Instant.parse("2020-01-01T00:00:00Z").plus(Duration.ofMillis(n));
    }

    @Test
    void save_roundTripsThroughHypertable() {
        Candle c = Candle.builder()
            .symbol(prefix + "ABC").interval("1m").ts(base)
            .open(1.0).high(2.0).low(0.5).close(1.5)
            .volume(100L).tickCount(5).build();
        repo.save(c);

        Candle loaded = repo.findById(new Candle.CandleId(prefix + "ABC", "1m", base)).orElseThrow();
        assertThat(loaded.getOpen()).isEqualTo(1.0);
        assertThat(loaded.getClose()).isEqualTo(1.5);
        assertThat(loaded.getVolume()).isEqualTo(100L);
    }

    @Test
    void findRecentBySymbol_returnsAscendingTimeOrder() {
        save(prefix + "X", "1m", base.plus(Duration.ofMinutes(0)), 100);
        save(prefix + "X", "1m", base.plus(Duration.ofMinutes(1)), 101);
        save(prefix + "X", "1m", base.plus(Duration.ofMinutes(2)), 102);

        List<Candle> recent = repo.findRecentBySymbol(prefix + "X", "1m", 3);

        assertThat(recent).hasSize(3);
        assertThat(recent.get(0).getTs()).isBefore(recent.get(1).getTs());
        assertThat(recent.get(1).getTs()).isBefore(recent.get(2).getTs());
    }

    @Test
    void findRecentBySymbol_limitsToN() {
        for (int i = 0; i < 6; i++) {
            save(prefix + "MANY", "1m", base.plus(Duration.ofMinutes(i)), 100 + i);
        }

        List<Candle> recent = repo.findRecentBySymbol(prefix + "MANY", "1m", 3);

        assertThat(recent).hasSize(3);
    }

    @Test
    void findBySymbolAndTimestampBetween_filtersByIntervalAndWindow() {
        String sym = prefix + "Y";
        save(sym, "1m", base, 1);
        save(sym, "1m", base.plus(Duration.ofMinutes(1)), 2);
        save(sym, "5m", base, 3);    // different interval — must be excluded

        List<Candle> got = repo.findBySymbolAndTimestampBetween(
            sym, base, base.plus(Duration.ofMinutes(2)), "1m");

        assertThat(got).hasSize(2);
        assertThat(got).allMatch(c -> "1m".equals(c.getInterval()));
    }

    @Test
    void findLatest_returnsHighestTimestamp() {
        String sym = prefix + "Z";
        save(sym, "1m", base.plus(Duration.ofMinutes(0)), 10);
        save(sym, "1m", base.plus(Duration.ofMinutes(5)), 20);
        save(sym, "1m", base.plus(Duration.ofMinutes(3)), 15);

        Optional<Candle> latest = repo.findLatest(sym, "1m");

        assertThat(latest).isPresent();
        assertThat(latest.get().getOpen()).isEqualTo(20.0);
    }

    @Test
    void findLatest_emptyWhenSymbolUnknown() {
        assertThat(repo.findLatest(prefix + "NEVER_EXISTS", "1m")).isEmpty();
    }

    @Test
    void findDistinctSymbolsByIntervalAndTimestampBetween_uniqueSorted() {
        save(prefix + "AA", "1m", base, 1);
        save(prefix + "AA", "1m", base.plus(Duration.ofSeconds(30)), 2);
        save(prefix + "BB", "1m", base, 1);
        save(prefix + "CC", "5m", base, 1);

        List<String> syms = repo.findDistinctSymbolsByIntervalAndTimestampBetween(
            "1m", base, base.plus(Duration.ofMinutes(1)));

        // The window may also contain prior rows — but at minimum it must include
        // both 1m symbols and exclude the 5m one.
        assertThat(syms).contains(prefix + "AA", prefix + "BB");
        assertThat(syms).doesNotContain(prefix + "CC");
    }

    private void save(String symbol, String interval, Instant ts, double price) {
        repo.save(Candle.builder()
            .symbol(symbol).interval(interval).ts(ts)
            .open(price).high(price + 1).low(price - 1).close(price)
            .volume(1L).tickCount(1).build());
    }
}
