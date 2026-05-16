package com.agentic.trading.util;

import java.time.Duration;

public interface RateLimiter {
    /** Block until a permit is available. */
    void acquire();

    /** Try to acquire a permit; return immediately. */
    boolean tryAcquire();

    /** Permit cap per period. */
    int permitsPerPeriod();

    Duration period();
}
