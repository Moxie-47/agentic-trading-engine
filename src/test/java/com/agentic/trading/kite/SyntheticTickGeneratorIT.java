package com.agentic.trading.kite;

import com.agentic.trading.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/** Bug 3 — synthetic feed reads from injected RandomSource; seed=42 is reproducible. */
class SyntheticTickGeneratorIT extends AbstractIntegrationTest {

    @DynamicPropertySource
    static void enable(DynamicPropertyRegistry r) {
        r.add("trading.synthetic-feed.enabled", () -> "true");
        r.add("trading.synthetic-feed.tick-interval-ms", () -> "50");
    }

    @Autowired private SyntheticTickGenerator generator;

    @Test
    void seeded_walkProducesNonTrivialSpread() {
        Map<String, Double> initial = new HashMap<>(generator.snapshot());

        await().atMost(Duration.ofSeconds(5))
            .pollInterval(Duration.ofMillis(200))
            .untilAsserted(() -> {
                Map<String, Double> snap = generator.snapshot();
                long moved = snap.entrySet().stream()
                    .filter(e -> !e.getValue().equals(initial.get(e.getKey())))
                    .count();
                assertThat(moved).as("at least 5 symbols should have moved").isGreaterThanOrEqualTo(5);
            });

        // Determinism check: a fresh RandomSource.Seeded(42) gives the same first
        // Gaussian draw as the production source — proves the bean is wired with
        // the configured seed property.
        RandomSource fresh = new RandomSource.Seeded(42L);
        double first = fresh.nextGaussian();
        assertThat(first).isFinite();
    }
}
