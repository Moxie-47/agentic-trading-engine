package com.agentic.trading.agents.core;

import com.agentic.trading.agents.entity.AgentMutation;
import com.agentic.trading.agents.orchestration.AgentCooldownManager;
import com.agentic.trading.agents.repository.AgentMutationRepository;
import com.agentic.trading.beliefs.service.BeliefMutationService;
import com.agentic.trading.eventsourcing.publisher.CognitiveEventPublisher;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Base for cognitive agents. Provides reliability-weighted mutation helpers
 * that respect cooldowns and write to agent_mutations + the WS topic.
 *
 * Concrete agents must implement {@link #agentId()}, {@link #displayName()},
 * {@link #subscribedEventTypes()}, {@link #evaluate()}, and (typically)
 * {@link #onEvent(com.agentic.trading.eventsourcing.entity.CognitiveEvent)}.
 */
@Slf4j
public abstract class AbstractCognitiveAgent implements CognitiveAgent {

    @Autowired protected BeliefMutationService beliefMutationService;
    @Autowired protected CognitiveEventPublisher eventPublisher;
    @Autowired protected AgentCooldownManager cooldownManager;
    @Autowired protected AgentMutationRepository mutationRepository;
    @Autowired protected SimpMessagingTemplate broker;

    private final AtomicReference<Double> reliability = new AtomicReference<>(0.5);
    private final AtomicReference<AgentHealth> currentHealth = new AtomicReference<>(AgentHealth.HEALTHY);

    protected void mutateTicker(String symbol, double delta, String reasoning, UUID causationId) {
        if (cooldownManager.isInCooldown(agentId())) {
            log.debug("[{}] cooldown, skip ticker mutation {}", agentId(), symbol);
            return;
        }
        beliefMutationService.mutateTickerBullish(symbol, delta, reliability.get(),
            agentId(), reasoning, causationId);
        recordMutation("TICKER", symbol, "bullish_confidence", delta, reasoning);
    }

    protected void mutateSector(String sector, double delta, String reasoning, UUID causationId) {
        if (cooldownManager.isInCooldown(agentId())) return;
        beliefMutationService.mutateSectorMomentum(sector, delta, reliability.get(),
            agentId(), reasoning, causationId);
        recordMutation("SECTOR", sector, "momentum_confidence", delta, reasoning);
    }

    protected void mutateMarket(double delta, String reasoning, UUID causationId) {
        if (cooldownManager.isInCooldown(agentId())) return;
        beliefMutationService.mutateMarketBullish(delta, reliability.get(),
            agentId(), reasoning, causationId);
        recordMutation("MARKET", "MARKET", "bullish_confidence", delta, reasoning);
    }

    private void recordMutation(String beliefType, String beliefKey, String field,
                                 double delta, String reasoning) {
        try {
            AgentMutation row = AgentMutation.builder()
                .agentId(agentId())
                .beliefType(beliefType)
                .beliefKey(beliefKey)
                .fieldMutated(field)
                .newConfidence(delta) // stores mutation delta, not post-mutation value (field name is misleading)
                .reasoning(reasoning)
                .build();
            mutationRepository.save(row);

            broker.convertAndSend(com.agentic.trading.constant.WebSocketTopics.AGENTS, Map.of(
                "agentId", agentId(),
                "beliefType", beliefType,
                "beliefKey", beliefKey,
                "field", field,
                "delta", delta,
                "reasoning", reasoning == null ? "" : reasoning
            ));
        } catch (Exception e) {
            log.warn("[{}] recordMutation failed: {}", agentId(), e.getMessage());
        }
    }

    @Override public double reliabilityScore() { return reliability.get(); }

    public void updateReliability(double newScore) {
        reliability.set(Math.max(0.1, Math.min(1.0, newScore)));
    }

    @Override public AgentHealth health() { return currentHealth.get(); }

    protected void setHealth(AgentHealth h) { currentHealth.set(h); }

    protected boolean isWithinMarketHours() {
        java.time.LocalTime now = java.time.LocalTime.now(java.time.ZoneId.of("Asia/Kolkata"));
        return !now.isBefore(java.time.LocalTime.of(9, 15))
            && !now.isAfter(java.time.LocalTime.of(15, 30));
    }

    protected boolean isCandleStale(com.agentic.trading.entity.Candle candle, int maxAgeMinutes) {
        if (candle == null || candle.getTs() == null) return true;
        return java.time.Instant.now().isAfter(candle.getTs().plusSeconds(maxAgeMinutes * 60L));
    }

    @Override
    public void onEvent(com.agentic.trading.eventsourcing.entity.CognitiveEvent event) {
        // default no-op; subclasses override if interested.
    }
}
