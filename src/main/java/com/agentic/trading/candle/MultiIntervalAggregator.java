package com.agentic.trading.candle;

import com.agentic.trading.entity.Candle;
import com.agentic.trading.repository.CandleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

/**
 * Builds higher-interval candles (5m, 15m) by rolling up 1m candles per
 * symbol. Runs once a minute; idempotently upserts the most-recent fully
 * completed 5m and 15m buckets per symbol.
 *
 * Bucket alignment uses epoch-minute modulo so all buckets are wall-clock
 * aligned (e.g. 5m buckets at :00, :05, :10).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MultiIntervalAggregator {

    private final CandleRepository candleRepository;

    @Scheduled(cron = "10 * * * * *")
    public void aggregate() {
        try {
            rollUp(5);
            long minute = Instant.now().truncatedTo(ChronoUnit.MINUTES).getEpochSecond() / 60;
            if ((minute - 1) % 15 == 14) rollUp(15);
        } catch (Exception e) {
            log.warn("[MIA] roll-up failed: {}", e.getMessage());
        }
    }

    @Transactional
    public int rollUp(int minutes) {
        Instant nowMinute = Instant.now().truncatedTo(ChronoUnit.MINUTES);
        long minutesSinceEpoch = nowMinute.getEpochSecond() / 60;
        long bucketStartMin = (minutesSinceEpoch / minutes - 1) * minutes;
        Instant bucketStart = Instant.ofEpochSecond(bucketStartMin * 60);
        Instant bucketEnd = bucketStart.plus(Duration.ofMinutes(minutes));

        List<String> symbols = candleRepository.findDistinctSymbolsByIntervalAndTimestampBetween(
            "1m", bucketStart, bucketEnd.minus(Duration.ofSeconds(1)));

        int written = 0;
        for (String symbol : symbols) {
            List<Candle> oneMins = candleRepository.findBySymbolAndTimestampBetween(
                symbol, bucketStart, bucketEnd.minus(Duration.ofSeconds(1)), "1m");
            if (oneMins.isEmpty()) continue;
            double open = oneMins.get(0).getOpen();
            double close = oneMins.get(oneMins.size() - 1).getClose();
            double high = oneMins.stream().mapToDouble(Candle::getHigh).max().orElse(open);
            double low = oneMins.stream().mapToDouble(Candle::getLow).min().orElse(open);
            long volume = oneMins.stream().mapToLong(Candle::getVolume).sum();
            int tickCount = oneMins.stream().mapToInt(Candle::getTickCount).sum();
            Candle rolled = Candle.builder()
                .symbol(symbol)
                .interval(minutes + "m")
                .ts(bucketStart)
                .open(open).high(high).low(low).close(close)
                .volume(volume)
                .tickCount(tickCount)
                .build();
            candleRepository.save(rolled);
            written++;
        }
        if (written > 0) log.debug("[MIA] {} {}m candles for bucket {}", written, minutes, bucketStart);
        return written;
    }
}
