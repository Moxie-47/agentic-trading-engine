package com.agentic.trading.candle;

import com.agentic.trading.entity.Candle;
import com.agentic.trading.kite.entity.RawTick;
import com.agentic.trading.kite.repository.RawTickRepository;
import com.agentic.trading.repository.CandleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Aggregates raw ticks into 1-minute OHLCV candles.
 *
 * On each invocation, scans the previous fully-completed minute for every
 * symbol that received ticks and upserts a candle row. Run by
 * {@link CandleScheduler} every minute.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AggregationEngine {

    private final RawTickRepository rawTickRepository;
    private final CandleRepository candleRepository;

    @Transactional
    public int aggregateMinute(Instant minuteStart) {
        Instant minuteEnd = minuteStart.plus(Duration.ofMinutes(1));

        // For minimal Phase 1 scope, find all symbols with ticks in this window via a single fetch.
        // (Production version would use a per-symbol distinct query or a streaming projection.)
        List<RawTick> ticks = rawTickRepository.findAll().stream()
            .filter(t -> t.getTs() != null
                && !t.getTs().isBefore(minuteStart)
                && t.getTs().isBefore(minuteEnd)
                && t.getSymbol() != null
                && t.getLastPrice() != null)
            .toList();

        if (ticks.isEmpty()) return 0;

        Map<String, List<RawTick>> bySymbol = new HashMap<>();
        for (RawTick t : ticks) {
            bySymbol.computeIfAbsent(t.getSymbol(), k -> new java.util.ArrayList<>()).add(t);
        }

        int written = 0;
        for (Map.Entry<String, List<RawTick>> e : bySymbol.entrySet()) {
            List<RawTick> list = e.getValue();
            double open  = list.get(0).getLastPrice();
            double close = list.get(list.size() - 1).getLastPrice();
            double high  = list.stream().mapToDouble(RawTick::getLastPrice).max().orElse(open);
            double low   = list.stream().mapToDouble(RawTick::getLastPrice).min().orElse(open);
            long volume  = list.stream()
                .filter(rt -> rt.getLastQuantity() != null)
                .mapToLong(RawTick::getLastQuantity)
                .sum();

            Candle candle = Candle.builder()
                .symbol(e.getKey())
                .interval("1m")
                .ts(minuteStart)
                .open(open).high(high).low(low).close(close)
                .volume(volume)
                .tickCount(list.size())
                .build();
            candleRepository.save(candle);
            written++;
        }

        log.debug("[CANDLE] aggregated {} symbols for minute {}", written, minuteStart);
        return written;
    }

    public static Instant previousMinuteStart(Instant now) {
        return now.truncatedTo(ChronoUnit.MINUTES).minus(Duration.ofMinutes(1));
    }
}
