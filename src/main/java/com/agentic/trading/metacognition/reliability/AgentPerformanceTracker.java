package com.agentic.trading.metacognition.reliability;

import com.agentic.trading.metacognition.repository.AgentPerformanceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AgentPerformanceTracker {

    private final AgentPerformanceRepository repository;

    public double averageAccuracy(String agentId) {
        Double v = repository.averageAccuracyForAgent(agentId);
        return v == null ? 0.0 : v;
    }
}
