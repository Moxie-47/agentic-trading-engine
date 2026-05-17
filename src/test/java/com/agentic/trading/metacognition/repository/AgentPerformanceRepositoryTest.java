package com.agentic.trading.metacognition.repository;

import com.agentic.trading.metacognition.entity.AgentPerformance;
import com.agentic.trading.support.AbstractDataJpaTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AgentPerformanceRepositoryTest extends AbstractDataJpaTest {

    @Autowired private AgentPerformanceRepository repo;

    private AgentPerformance row(String id, LocalDate d, double acc) {
        return AgentPerformance.builder()
            .agentId(id).evaluationDate(d).marketRegime("TREND_UP")
            .mutationsMade(10).correctlyDirectional(7).incorrectlyDirectional(3)
            .predictionAccuracy(acc).avgConfidenceAtMutation(0.8)
            .calibrationError(0.05).build();
    }

    @Test
    void findByEvaluationDate_filtersByDate() {
        repo.save(row("a1", LocalDate.now(), 0.7));
        repo.save(row("a2", LocalDate.now().minusDays(1), 0.6));
        List<AgentPerformance> today = repo.findByEvaluationDate(LocalDate.now());
        assertThat(today).hasSize(1).extracting(AgentPerformance::getAgentId)
            .containsExactly("a1");
    }

    @Test
    void findByAgentIdOrderByEvaluationDateDesc_returnsNewestFirst() {
        repo.save(row("agentX", LocalDate.now().minusDays(2), 0.5));
        repo.save(row("agentX", LocalDate.now(), 0.8));
        repo.save(row("agentX", LocalDate.now().minusDays(1), 0.6));
        List<AgentPerformance> out = repo.findByAgentIdOrderByEvaluationDateDesc("agentX");
        assertThat(out).extracting(AgentPerformance::getPredictionAccuracy)
            .containsExactly(0.8, 0.6, 0.5);
    }

    @Test
    void averageAccuracyForAgent_avgsAcrossRows() {
        repo.save(row("avgAgent", LocalDate.now(), 0.5));
        repo.save(row("avgAgent", LocalDate.now().minusDays(1), 0.7));
        repo.save(row("avgAgent", LocalDate.now().minusDays(2), 0.9));
        Double avg = repo.averageAccuracyForAgent("avgAgent");
        assertThat(avg).isCloseTo(0.7, org.assertj.core.data.Offset.offset(1e-6));
    }

    @Test
    void averageAccuracyForAgent_nullForUnknown() {
        assertThat(repo.averageAccuracyForAgent("nobody")).isNull();
    }
}
