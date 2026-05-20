package com.agentic.trading.execution.safety;

import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.execution.repository.DailyRiskStatsRepository;
import com.agentic.trading.execution.repository.PositionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

class RecursiveRiskLimiterCooldownTest {

    private RecursiveRiskLimiter limiter;

    @BeforeEach
    void setUp() {
        limiter = new RecursiveRiskLimiter(
            mock(PositionRepository.class),
            mock(TickerBeliefStateRepository.class),
            mock(DailyRiskStatsRepository.class)
        );
    }

    @Test
    void notOnCooldown_initially() {
        assertThat(limiter.isSectorOnCooldown("IT")).isFalse();
    }

    @Test
    void onCooldown_afterStopOut() {
        limiter.recordSectorStopOut("IT");
        assertThat(limiter.isSectorOnCooldown("IT")).isTrue();
    }

    @Test
    void otherSector_notAffected() {
        limiter.recordSectorStopOut("IT");
        assertThat(limiter.isSectorOnCooldown("BANKING")).isFalse();
    }

    @Test
    void notOnCooldown_whenCooldownExpired() throws Exception {
        limiter.recordSectorStopOut("IT");
        // set cooldown to 0 min via reflection
        var field = RecursiveRiskLimiter.class.getDeclaredField("sectorCooldownMinutes");
        field.setAccessible(true);
        field.set(limiter, 0L);
        // with 0 minutes, it expires immediately
        assertThat(limiter.isSectorOnCooldown("IT")).isFalse();
    }

    @Test
    void nullSector_neverOnCooldown() {
        limiter.recordSectorStopOut(null);
        assertThat(limiter.isSectorOnCooldown(null)).isFalse();
    }

    @Test
    void secondStopOut_resetsCooldown() throws Exception {
        limiter.recordSectorStopOut("IT");
        Thread.sleep(100);
        limiter.recordSectorStopOut("IT");
        assertThat(limiter.isSectorOnCooldown("IT")).isTrue();
    }
}
