package com.agentic.trading.propagation.engine;

import com.agentic.trading.beliefs.service.BeliefMutationService;
import com.agentic.trading.constant.WebSocketTopics;
import com.agentic.trading.propagation.dampening.DampeningService;
import com.agentic.trading.propagation.entity.PropagationEvent;
import com.agentic.trading.propagation.graph.BeliefDependencyGraph;
import com.agentic.trading.propagation.graph.DependencyEdge;
import com.agentic.trading.propagation.repository.PropagationEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Recursive belief propagation.
 *
 * When a belief mutates, downstream edges propagate a dampened delta.
 * The propagation engine applies: delta * edge.weight * dampening^depth
 * BeliefMutationService then applies: * reliabilityScore * dampening
 * Net effective delta: delta * edge.weight * reliabilityScore * dampening^(depth+1)
 *
 * - Stops at maxDepth (default 6).
 * - Skips deltas below 0.005 (insignificant).
 * - Cycle detection via visited set keyed on "TYPE:KEY".
 * - Records a PropagationEvent for observability.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RecursivePropagationEngine {

    private final BeliefDependencyGraph dependencyGraph;
    private final BeliefMutationService beliefMutationService;
    private final DampeningService dampeningService;
    private final PropagationEventRepository propagationRepo;
    private final SimpMessagingTemplate broker;

    @Value("${trading.belief.propagation-depth:6}")
    private int maxDepth;

    public PropagationResult propagate(String beliefType, String beliefKey, String mutatedField,
                                        double delta, double reliabilityScore,
                                        UUID causationEventId, UUID correlationId) {
        Instant start = Instant.now();
        AtomicInteger affected = new AtomicInteger();
        Set<String> visited = new HashSet<>();
        visited.add(beliefType + ":" + beliefKey);

        propagateRecursive(beliefType, beliefKey, mutatedField, delta, reliabilityScore,
            causationEventId, correlationId, 0, affected, visited);

        long durationMs = Duration.between(start, Instant.now()).toMillis();
        PropagationEvent record = PropagationEvent.builder()
            .triggerEventId(causationEventId == null ? UUID.randomUUID() : causationEventId)
            .triggerBeliefKey(beliefKey)
            .propagationDepth(maxDepth)
            .beliefsAffected(affected.get())
            .correlationId(correlationId)
            .durationMs(durationMs)
            .build();
        propagationRepo.save(record);

        try {
            broker.convertAndSend(WebSocketTopics.PROPAGATION, Map.of(
                "trigger", beliefKey,
                "affected", affected.get(),
                "depth", maxDepth,
                "durationMs", durationMs
            ));
        } catch (Exception e) {
            log.debug("[WS] propagation push failed: {}", e.getMessage());
        }

        log.debug("[PROPAGATE] {}:{} affected={} ms={}", beliefType, beliefKey, affected.get(), durationMs);
        return PropagationResult.builder()
            .beliefsAffected(affected.get())
            .depthReached(maxDepth)
            .durationMs(durationMs)
            .build();
    }

    private void propagateRecursive(String sourceType, String sourceKey, String mutatedField,
                                     double delta, double reliability,
                                     UUID causationId, UUID correlationId,
                                     int depth, AtomicInteger affected, Set<String> visited) {
        if (depth >= maxDepth) return;
        for (DependencyEdge edge : dependencyGraph.getDownstreamEdges(sourceType, sourceKey)) {
            double propagated = delta * edge.getPropagationWeight()
                * Math.pow(dampeningService.dampeningFactor(), depth);
            if (Math.abs(propagated) < 0.005) continue;

            String visitKey = edge.getTargetType() + ":" + edge.getTargetKey();
            if (visited.contains(visitKey)) continue;
            visited.add(visitKey);

            applyPropagatedMutation(edge, propagated, reliability, causationId, depth + 1);
            affected.incrementAndGet();

            propagateRecursive(edge.getTargetType(), edge.getTargetKey(), mutatedField,
                propagated, reliability, causationId, correlationId,
                depth + 1, affected, visited);
        }
    }

    private void applyPropagatedMutation(DependencyEdge edge, double delta, double reliability,
                                          UUID causationId, int depth) {
        String reason = String.format("Propagated from %s:%s depth=%d delta=%.4f",
            edge.getSourceType(), edge.getSourceKey(), depth, delta);

        switch (edge.getTargetType()) {
            case "SECTOR" -> beliefMutationService.mutateSectorMomentum(
                edge.getTargetKey(), delta, reliability, "PropagationEngine", reason, causationId);
            case "TICKER" -> beliefMutationService.mutateTickerBullish(
                edge.getTargetKey(), delta, reliability, "PropagationEngine", reason, causationId);
            case "MARKET" -> beliefMutationService.mutateMarketBullish(
                delta, reliability, "PropagationEngine", reason, causationId);
            default -> { /* unknown target type, skip */ }
        }
    }
}
