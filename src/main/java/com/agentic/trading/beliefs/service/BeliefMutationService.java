package com.agentic.trading.beliefs.service;

import com.agentic.trading.beliefs.entity.*;
import com.agentic.trading.beliefs.mutation.BeliefMutationType;
import com.agentic.trading.beliefs.repository.*;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.eventsourcing.publisher.CognitiveEventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Single entry point for mutating any belief state.
 * Applies reliability-weighted dampening, clamps to [min,max], writes an
 * audit row, broadcasts a cognitive event, and pushes a WebSocket update.
 *
 * NEVER call setBullishConfidence() directly on a belief state from outside
 * this service. All belief changes must flow through here for traceability.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BeliefMutationService {

    private final MarketBeliefStateRepository marketRepo;
    private final SectorBeliefStateRepository sectorRepo;
    private final TickerBeliefStateRepository tickerRepo;
    private final BeliefMutationLogRepository mutationLogRepo;
    private final CognitiveEventPublisher eventPublisher;
    private final SimpMessagingTemplate broker;
    private final ApplicationEventPublisher applicationEventPublisher;
    private final BeliefCircuitBreaker circuitBreaker;

    @Value("${trading.belief.dampening-factor:0.75}")
    private double dampeningFactor;

    @Value("${trading.belief.min-confidence:0.05}")
    private double minConfidence;

    @Value("${trading.belief.max-confidence:0.99}")
    private double maxConfidence;

    @Transactional
    public void mutateMarketBullish(double delta, double reliabilityScore,
                                     String sourceAgent, String reasoning, UUID causationId) {
        if (!circuitBreaker.allowMutation("MARKET")) return;
        MarketBeliefState state = marketRepo.findSingleton();
        double effectiveDelta = delta * reliabilityScore * dampeningFactor;
        double oldVal = state.getBullishConfidence();
        double newVal = clamp(oldVal + effectiveDelta);

        state.setBullishConfidence(newVal);
        state.setLastMutationReason(reasoning);
        state.setLastCausationEvent(causationId);
        marketRepo.save(state);

        writeMutation(BeliefMutationType.MARKET, "MARKET", "bullish_confidence",
            oldVal, newVal, effectiveDelta, sourceAgent, causationId, reasoning);

        eventPublisher.publish(CognitiveEventType.BELIEF_MUTATED, "MARKET", "MARKET",
            Map.of("field", "bullish_confidence",
                   "old", oldVal, "new", newVal, "delta", effectiveDelta,
                   "source", sourceAgent == null ? "" : sourceAgent,
                   "reasoning", reasoning == null ? "" : reasoning),
            sourceAgent, causationId);

        broadcast("MARKET", "MARKET", "bullish_confidence", oldVal, newVal, sourceAgent, reasoning);
    }

    @Transactional
    public void mutateMarketBearish(double delta, double reliabilityScore,
                                     String sourceAgent, String reasoning, UUID causationId) {
        if (!circuitBreaker.allowMutation("MARKET")) return;
        MarketBeliefState state = marketRepo.findSingleton();
        double effectiveDelta = delta * reliabilityScore * dampeningFactor;
        double oldVal = state.getBearishConfidence();
        double newVal = clamp(oldVal + effectiveDelta);
        state.setBearishConfidence(newVal);
        state.setLastMutationReason(reasoning);
        state.setLastCausationEvent(causationId);
        marketRepo.save(state);
        writeMutation(BeliefMutationType.MARKET, "MARKET", "bearish_confidence",
            oldVal, newVal, effectiveDelta, sourceAgent, causationId, reasoning);
        broadcast("MARKET", "MARKET", "bearish_confidence", oldVal, newVal, sourceAgent, reasoning);
    }

    @Transactional
    public void mutateSectorMomentum(String sector, double delta, double reliabilityScore,
                                      String sourceAgent, String reasoning, UUID causationId) {
        if (!circuitBreaker.allowMutation(sector)) return;
        SectorBeliefState state = sectorRepo.findBySectorName(sector).orElse(null);
        if (state == null) {
            log.debug("[BELIEF] unknown sector {} — skipping mutation", sector);
            return;
        }
        double effectiveDelta = delta * reliabilityScore * dampeningFactor;
        double oldVal = state.getMomentumConfidence();
        double newVal = clamp(oldVal + effectiveDelta);
        state.setMomentumConfidence(newVal);
        state.setLastMutationReason(reasoning);
        state.setLastCausationEvent(causationId);
        sectorRepo.save(state);

        writeMutation(BeliefMutationType.SECTOR, sector, "momentum_confidence",
            oldVal, newVal, effectiveDelta, sourceAgent, causationId, reasoning);

        eventPublisher.publish(CognitiveEventType.SECTOR_SHIFTED, sector, "SECTOR",
            Map.of("sector", sector, "field", "momentum_confidence",
                   "old", oldVal, "new", newVal,
                   "source", sourceAgent == null ? "" : sourceAgent),
            sourceAgent, causationId);

        broadcast("SECTOR", sector, "momentum_confidence", oldVal, newVal, sourceAgent, reasoning);
    }

    @Transactional
    public void mutateTickerBullish(String symbol, double delta, double reliabilityScore,
                                     String sourceAgent, String reasoning, UUID causationId) {
        symbol = normalizeSymbol(symbol);
        if (!circuitBreaker.allowMutation(symbol)) return;
        TickerBeliefState state = tickerRepo.findBySymbol(symbol).orElse(null);
        if (state == null) {
            log.debug("[BELIEF] unknown ticker {} — skipping mutation", symbol);
            return;
        }

        double effectiveDelta = delta * reliabilityScore * dampeningFactor;
        double oldVal = state.getBullishConfidence();
        double newVal = clamp(oldVal + effectiveDelta);

        state.setBullishConfidence(newVal);
        state.setLastMutationReason(reasoning);
        state.setLastCausationEvent(causationId);
        tickerRepo.save(state);

        writeMutation(BeliefMutationType.TICKER, symbol, "bullish_confidence",
            oldVal, newVal, effectiveDelta, sourceAgent, causationId, reasoning);

        eventPublisher.publish(CognitiveEventType.BELIEF_MUTATED, symbol, "TICKER",
            Map.of("symbol", symbol, "field", "bullish_confidence",
                   "old", oldVal, "new", newVal,
                   "source", sourceAgent == null ? "" : sourceAgent,
                   "reasoning", reasoning == null ? "" : reasoning),
            sourceAgent, causationId);

        broadcast("TICKER", symbol, "bullish_confidence", oldVal, newVal, sourceAgent, reasoning);
    }

    @Transactional
    public void mutateTickerBearish(String symbol, double delta, double reliabilityScore,
                                     String sourceAgent, String reasoning, UUID causationId) {
        symbol = normalizeSymbol(symbol);
        if (!circuitBreaker.allowMutation(symbol)) return;
        TickerBeliefState state = tickerRepo.findBySymbol(symbol).orElse(null);
        if (state == null) {
            log.debug("[BELIEF] unknown ticker {} — skipping mutation", symbol);
            return;
        }

        double effectiveDelta = delta * reliabilityScore * dampeningFactor;
        double oldVal = state.getBearishConfidence();
        double newVal = clamp(oldVal + effectiveDelta);
        state.setBearishConfidence(newVal);
        state.setLastMutationReason(reasoning);
        state.setLastCausationEvent(causationId);
        tickerRepo.save(state);

        writeMutation(BeliefMutationType.TICKER, symbol, "bearish_confidence",
            oldVal, newVal, effectiveDelta, sourceAgent, causationId, reasoning);
        broadcast("TICKER", symbol, "bearish_confidence", oldVal, newVal, sourceAgent, reasoning);
    }

    private String normalizeSymbol(String symbol) {
        if (symbol == null) return "";
        symbol = symbol.trim().toUpperCase();
        if (symbol.endsWith(".NS")) symbol = symbol.substring(0, symbol.length() - 3);
        if (symbol.endsWith(".BO")) symbol = symbol.substring(0, symbol.length() - 3);
        return symbol;
    }

    private double clamp(double v) {
        return Math.max(minConfidence, Math.min(maxConfidence, v));
    }

    private void writeMutation(BeliefMutationType type, String key, String field,
                                double oldV, double newV, double delta,
                                String source, UUID causationId, String reasoning) {
        BeliefMutationLog row = BeliefMutationLog.builder()
            .beliefType(type.name())
            .beliefKey(key)
            .fieldMutated(field)
            .oldValue(oldV)
            .newValue(newV)
            .mutationDelta(newV - oldV)
            .mutationSource(source == null ? "unknown" : source)
            .causationEvent(causationId)
            .reasoning(reasoning)
            .build();
        mutationLogRepo.save(row);
    }

    private void broadcast(String type, String key, String field, double oldV, double newV,
                            String source, String reasoning) {
        try {
            Map<String, Object> msg = new HashMap<>();
            msg.put("beliefType", type);
            msg.put("beliefKey", key);
            msg.put("field", field);
            msg.put("old", oldV);
            msg.put("new", newV);
            msg.put("delta", newV - oldV);
            msg.put("source", source);
            msg.put("reasoning", reasoning);
            broker.convertAndSend(com.agentic.trading.constant.WebSocketTopics.BELIEFS, msg);
        } catch (Exception e) {
            log.warn("[WS] broadcast failed: {}", e.getMessage());
        }
        try {
            applicationEventPublisher.publishEvent(
                new BeliefMutatedAppEvent(type, key, field, oldV, newV, source));
        } catch (Exception e) {
            log.debug("[APP-EVENT] publish failed: {}", e.getMessage());
        }
    }
}
