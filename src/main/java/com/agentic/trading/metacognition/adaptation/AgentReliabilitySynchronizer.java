package com.agentic.trading.metacognition.adaptation;

import com.agentic.trading.agents.core.AbstractCognitiveAgent;
import com.agentic.trading.agents.core.AgentRegistry;
import com.agentic.trading.agents.core.CognitiveAgent;
import com.agentic.trading.agents.entity.CognitiveAgentEntity;
import com.agentic.trading.agents.repository.CognitiveAgentRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/**
 * Syncs persisted reliability_score in cognitive_agents into each running
 * AbstractCognitiveAgent's in-memory reliability field. Without this, the
 * metacog DB updates from AgentReliabilityEngine + BeliefWeightAdaptationService
 * are invisible at runtime — agents would keep weighing mutations at 0.5.
 *
 * Runs once on startup (so reliability survives restarts) and again every 60 s
 * to pick up persisted adjustments without requiring a restart.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AgentReliabilitySynchronizer {

    private final AgentRegistry agentRegistry;
    private final CognitiveAgentRepository agentRepository;

    @PostConstruct
    public void onStartup() {
        sync();
    }

    @Scheduled(fixedRate = 60_000, initialDelay = 30_000)
    public void sync() {
        int synced = 0;
        for (CognitiveAgent agent : agentRegistry.all()) {
            if (!(agent instanceof AbstractCognitiveAgent abstractAgent)) continue;
            CognitiveAgentEntity entity = agentRepository.findById(agent.agentId()).orElse(null);
            if (entity == null || entity.getReliabilityScore() == null) continue;
            double current = abstractAgent.reliabilityScore();
            double persisted = entity.getReliabilityScore();
            if (Math.abs(current - persisted) > 0.001) {
                abstractAgent.updateReliability(persisted);
                synced++;
                log.debug("[RELIABILITY-SYNC] {} {} -> {}", agent.agentId(),
                    String.format("%.3f", current), String.format("%.3f", persisted));
            }
        }
        if (synced > 0) log.info("[RELIABILITY-SYNC] synced {} agents", synced);
    }
}
