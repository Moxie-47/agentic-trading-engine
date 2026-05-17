package com.agentic.trading.metacognition.evaluation;

import com.agentic.trading.metacognition.entity.AgentPerformance;
import com.agentic.trading.metacognition.repository.AgentPerformanceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class RegimePerformanceAnalyzerTest {

    private AgentPerformanceRepository repo;
    private RegimePerformanceAnalyzer analyzer;

    @BeforeEach
    void setUp() {
        repo = Mockito.mock(AgentPerformanceRepository.class);
        analyzer = new RegimePerformanceAnalyzer(repo);
    }

    private AgentPerformance row(String id, String regime, double acc) {
        return AgentPerformance.builder()
            .agentId(id).evaluationDate(LocalDate.now())
            .marketRegime(regime).predictionAccuracy(acc).build();
    }

    @Test
    void bestAgentsForRegime_filtersByRegime() {
        Mockito.when(repo.findAll()).thenReturn(List.of(
            row("a1", "TREND_UP", 0.9),
            row("a2", "CHOP", 0.6),
            row("a3", "TREND_UP", 0.7)
        ));
        List<AgentPerformance> out = analyzer.bestAgentsForRegime("TREND_UP", 5);
        assertThat(out).extracting(AgentPerformance::getAgentId).containsExactly("a1", "a3");
    }

    @Test
    void bestAgentsForRegime_sortsByAccuracyDesc_andLimits() {
        Mockito.when(repo.findAll()).thenReturn(List.of(
            row("a1", "X", 0.5),
            row("a2", "X", 0.9),
            row("a3", "X", 0.7)
        ));
        List<AgentPerformance> out = analyzer.bestAgentsForRegime("X", 2);
        assertThat(out).extracting(AgentPerformance::getAgentId).containsExactly("a2", "a3");
    }

    @Test
    void bestAgentsForRegime_emptyWhenNoMatch() {
        Mockito.when(repo.findAll()).thenReturn(List.of(row("a1", "Y", 0.9)));
        assertThat(analyzer.bestAgentsForRegime("Z", 10)).isEmpty();
    }

    @Test
    void bestAgentsForRegime_handlesNullAccuracyAsZero() {
        Mockito.when(repo.findAll()).thenReturn(List.of(
            row("a1", "X", 0.5),
            AgentPerformance.builder().agentId("a2").evaluationDate(LocalDate.now())
                .marketRegime("X").predictionAccuracy(null).build()
        ));
        List<AgentPerformance> out = analyzer.bestAgentsForRegime("X", 2);
        assertThat(out).extracting(AgentPerformance::getAgentId).containsExactly("a1", "a2");
    }
}
