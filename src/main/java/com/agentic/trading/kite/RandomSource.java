package com.agentic.trading.kite;

import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Pluggable source of randomness for the synthetic tick generator. Lets tests
 * inject a seeded {@link Random} for deterministic price sequences.
 */
public interface RandomSource {
    double nextGaussian();
    int nextInt(int origin, int boundExclusive);

    /** Default: non-deterministic, per-thread. */
    final class ThreadLocal implements RandomSource {
        @Override public double nextGaussian() { return ThreadLocalRandom.current().nextGaussian(); }
        @Override public int nextInt(int origin, int bound) { return ThreadLocalRandom.current().nextInt(origin, bound); }
    }

    /** Seeded; synchronized for use across virtual threads if scheduled-pool grows. */
    final class Seeded implements RandomSource {
        private final Random random;
        public Seeded(long seed) { this.random = new Random(seed); }
        @Override public synchronized double nextGaussian() { return random.nextGaussian(); }
        @Override public synchronized int nextInt(int origin, int bound) { return origin + random.nextInt(bound - origin); }
    }
}
