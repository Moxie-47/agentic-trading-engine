package com.agentic.trading.metacognition.reliability;

import com.agentic.trading.metacognition.repository.AgentPerformanceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import static org.assertj.core.api.Assertions.assertThat;

class AgentPerformanceTrackerTest {

    private AgentPerformanceRepository repo;
    private AgentPerformanceTracker tracker;

    @BeforeEach
    void setUp() {
        repo = Mockito.mock(AgentPerformanceRepository.class);
        tracker = new AgentPerformanceTracker(repo);
    }

    @Test
    void averageAccuracy_returnsZeroWhenNull() {
        Mockito.when(repo.averageAccuracyForAgent("agentX")).thenReturn(null);
        assertThat(tracker.averageAccuracy("agentX")).isEqualTo(0.0);
    }

    @Test
    void averageAccuracy_returnsRepoValue() {
        Mockito.when(repo.averageAccuracyForAgent("agentX")).thenReturn(0.73);
        assertThat(tracker.averageAccuracy("agentX")).isEqualTo(0.73);
    }
}
