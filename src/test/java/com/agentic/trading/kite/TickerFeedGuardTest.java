package com.agentic.trading.kite;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TickerFeedGuardTest {

    @Test
    void feedNotLost_whenNoTicksReceived() {
        // kite disabled — never got ticks — should not block
        TickerFeedGuard guard = new TickerFeedGuard();
        assertThat(guard.isFeedLost()).isFalse();
    }

    @Test
    void feedNotLost_whenTicksReceivedRecently() {
        TickerFeedGuard guard = new TickerFeedGuard();
        guard.recordTicks();
        // immediately check — well within threshold
        assertThat(guard.isFeedLost()).isFalse();
    }

    @Test
    void recordTicks_updatesLastTickAt() {
        TickerFeedGuard guard = new TickerFeedGuard();
        assertThat(guard.getLastTickAt()).isNull();
        guard.recordTicks();
        assertThat(guard.getLastTickAt()).isNotNull();
    }

    @Test
    void feedLost_whenThresholdExceeded() throws Exception {
        TickerFeedGuard guard = new TickerFeedGuard();
        // Use reflection to set threshold to 0 seconds to simulate expiry
        var field = TickerFeedGuard.class.getDeclaredField("feedLostThresholdSeconds");
        field.setAccessible(true);
        field.set(guard, 0L);

        guard.recordTicks();
        // Even with threshold=0, Duration.getSeconds() for a just-recorded instant
        // might return 0. Sleep 1 second to ensure > 0.
        Thread.sleep(1001);

        assertThat(guard.isFeedLost()).isTrue();
    }
}
