package com.agentic.trading.util;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-domain politeness limiter: at most N requests per period to any single
 * domain (default 2 rps). Use {@link #acquireFor(String)} before hitting a URL.
 */
public class DomainRateLimiter {

    private final ConcurrentHashMap<String, TokenBucketRateLimiter> buckets = new ConcurrentHashMap<>();
    private final int perDomainPermits;
    private final Duration period;

    public DomainRateLimiter(int perDomainPermits, Duration period) {
        this.perDomainPermits = perDomainPermits;
        this.period = period;
    }

    public void acquireFor(String host) {
        buckets.computeIfAbsent(host == null ? "" : host,
            k -> new TokenBucketRateLimiter(perDomainPermits, period)).acquire();
    }

    public boolean tryAcquireFor(String host) {
        return buckets.computeIfAbsent(host == null ? "" : host,
            k -> new TokenBucketRateLimiter(perDomainPermits, period)).tryAcquire();
    }
}
