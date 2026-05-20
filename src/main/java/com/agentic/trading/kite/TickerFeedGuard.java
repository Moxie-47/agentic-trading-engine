package com.agentic.trading.kite;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Tracks whether the Kite ticker feed is alive.
 * Updated by KiteTickerClient on each tick batch; queried by execution components.
 * Feed is considered "lost" when no ticks received for feedLostThresholdSeconds.
 */
@Component
@Slf4j
public class TickerFeedGuard {

    @Value("${trading.ticker.feed-lost-threshold-seconds:60}")
    private long feedLostThresholdSeconds;

    private final AtomicReference<Instant> lastTickAt = new AtomicReference<>(null);

    public void recordTicks() {
        Instant prev = lastTickAt.getAndSet(Instant.now());
        if (prev == null) {
            log.info("[FEED-GUARD] first ticks recorded; feed is live");
        }
    }

    public boolean isFeedLost() {
        Instant last = lastTickAt.get();
        if (last == null) return false; // never received ticks (kite disabled), don't block
        boolean lost = Duration.between(last, Instant.now()).getSeconds() > feedLostThresholdSeconds;
        if (lost) {
            log.warn("[FEED-GUARD] feed lost: last tick was {}s ago",
                Duration.between(last, Instant.now()).getSeconds());
        }
        return lost;
    }

    public Instant getLastTickAt() {
        return lastTickAt.get();
    }
}
