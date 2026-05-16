package com.agentic.trading.candle;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
@Slf4j
public class CandleScheduler {

    private final AggregationEngine aggregationEngine;

    /**
     * Run a few seconds after each minute boundary so all ticks for the
     * just-finished minute are durably written before aggregation.
     */
    @Scheduled(cron = "5 * * * * *")
    public void aggregate() {
        try {
            Instant minute = AggregationEngine.previousMinuteStart(Instant.now());
            aggregationEngine.aggregateMinute(minute);
        } catch (Exception e) {
            log.error("[CANDLE] aggregation failed: {}", e.getMessage());
        }
    }
}
