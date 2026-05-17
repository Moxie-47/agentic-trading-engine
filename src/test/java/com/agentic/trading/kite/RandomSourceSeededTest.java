package com.agentic.trading.kite;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RandomSourceSeededTest {

    @Test
    void seeded_producesDeterministicGaussianSequence() {
        RandomSource a = new RandomSource.Seeded(42);
        RandomSource b = new RandomSource.Seeded(42);
        double[] sa = new double[10];
        double[] sb = new double[10];
        for (int i = 0; i < 10; i++) {
            sa[i] = a.nextGaussian();
            sb[i] = b.nextGaussian();
        }
        assertThat(sa).containsExactly(sb);
    }

    @Test
    void seeded_producesDeterministicIntSequence() {
        RandomSource a = new RandomSource.Seeded(7);
        RandomSource b = new RandomSource.Seeded(7);
        for (int i = 0; i < 100; i++) {
            assertThat(a.nextInt(50, 500)).isEqualTo(b.nextInt(50, 500));
        }
    }

    @Test
    void threadLocal_canBeCalledRepeatedly() {
        RandomSource r = new RandomSource.ThreadLocal();
        for (int i = 0; i < 5; i++) {
            r.nextGaussian();
            int n = r.nextInt(1, 100);
            assertThat(n).isBetween(1, 99);
        }
    }
}
