package com.agentic.trading.metacognition.evaluation;

import com.agentic.trading.metacognition.entity.AgentPerformance;
import com.agentic.trading.metacognition.repository.AgentPerformanceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class RegimePerformanceAnalyzer {

    private final AgentPerformanceRepository repository;

    public List<AgentPerformance> bestAgentsForRegime(String regime, int limit) {
        return repository.findAll().stream()
            .filter(p -> regime.equals(p.getMarketRegime()))
            .sorted(Comparator.comparingDouble(
                (AgentPerformance p) -> p.getPredictionAccuracy() == null ? 0 : p.getPredictionAccuracy()).reversed())
            .limit(limit)
            .toList();
    }
}
