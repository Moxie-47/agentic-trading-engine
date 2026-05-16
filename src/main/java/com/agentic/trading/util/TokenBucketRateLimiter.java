package com.agentic.trading.util;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Lightweight token bucket. Refills tokens at a steady rate up to the cap.
 * Thread-safe via CAS loop on {@link AtomicLong} state encoding tokens + last refill ts.
 */
public class TokenBucketRateLimiter implements RateLimiter {

    private final int capacity;
    private final Duration period;
    private final double tokensPerNanos;

    /** Packed state: high 32 = tokens, low 32 = lastRefillNanosSinceStart / 1_000_000. */
    private final AtomicLong tokensTimes1000 = new AtomicLong();
    private final AtomicLong lastRefillNanos;

    public TokenBucketRateLimiter(int permitsPerPeriod, Duration period) {
        if (permitsPerPeriod <= 0) throw new IllegalArgumentException("permits>0");
        if (period.isZero() || period.isNegative()) throw new IllegalArgumentException("period>0");
        this.capacity = permitsPerPeriod;
        this.period = period;
        this.tokensPerNanos = (double) permitsPerPeriod / period.toNanos();
        this.tokensTimes1000.set((long) capacity * 1000L);
        this.lastRefillNanos = new AtomicLong(System.nanoTime());
    }

    @Override
    public void acquire() {
        while (!tryAcquire()) {
            try { Thread.sleep(20); } catch (InterruptedException e) { Thread.currentThread().interrupt(); return; }
        }
    }

    @Override
    public boolean tryAcquire() {
        refill();
        long current;
        do {
            current = tokensTimes1000.get();
            if (current < 1000) return false;
        } while (!tokensTimes1000.compareAndSet(current, current - 1000));
        return true;
    }

    private void refill() {
        long now = System.nanoTime();
        long last = lastRefillNanos.get();
        long elapsed = now - last;
        if (elapsed <= 0) return;
        long add = (long) (elapsed * tokensPerNanos * 1000L);
        if (add <= 0) return;
        if (lastRefillNanos.compareAndSet(last, now)) {
            long current, updated;
            do {
                current = tokensTimes1000.get();
                updated = Math.min((long) capacity * 1000L, current + add);
            } while (!tokensTimes1000.compareAndSet(current, updated));
        }
    }

    @Override public int permitsPerPeriod() { return capacity; }
    @Override public Duration period() { return period; }
}
