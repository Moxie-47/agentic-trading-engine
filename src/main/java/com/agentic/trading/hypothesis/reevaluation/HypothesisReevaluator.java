package com.agentic.trading.hypothesis.reevaluation;

import com.agentic.trading.beliefs.entity.MarketBeliefState;
import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.MarketBeliefStateRepository;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.constant.WebSocketTopics;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.eventsourcing.publisher.CognitiveEventPublisher;
import com.agentic.trading.execution.entity.Position;
import com.agentic.trading.execution.lifecycle.PositionState;
import com.agentic.trading.execution.repository.PositionRepository;
import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import com.agentic.trading.hypothesis.lifecycle.HypothesisLifecycleManager;
import com.agentic.trading.hypothesis.lifecycle.HypothesisState;
import com.agentic.trading.hypothesis.repository.TradeHypothesisRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class HypothesisReevaluator {

    private final TradeHypothesisRepository hypothesisRepo;
    private final TickerBeliefStateRepository tickerRepo;
    private final MarketBeliefStateRepository marketRepo;
    private final CognitiveEventPublisher eventPublisher;
    private final HypothesisLifecycleManager lifecycle;
    private final SimpMessagingTemplate broker;
    private final PositionRepository positionRepository;

    @Scheduled(fixedRate = 60_000, initialDelay = 90_000)
    @Transactional
    public void reevaluate() {
        for (TradeHypothesis h : hypothesisRepo.findActiveHypotheses()) {
            TickerBeliefState belief = tickerRepo.findBySymbol(h.getSymbol()).orElse(null);
            if (belief == null) {
                lifecycle.invalidate(h, "Ticker belief disappeared");
                continue;
            }
            MarketBeliefState market = marketRepo.findSingleton();
            if ("PANIC".equals(market.getActiveRegime())) {
                lifecycle.invalidate(h, "Market regime PANIC");
                continue;
            }
            Double beliefConf = "SHORT".equalsIgnoreCase(h.getDirection())
                ? belief.getBearishConfidence()
                : belief.getBullishConfidence();
            if (beliefConf == null) beliefConf = 0.5;
            double newConfidence = applyPricePenalty(h, beliefConf);
            double contra = belief.getContradictionScore() == null ? 0 : belief.getContradictionScore();
            HypothesisState newState = computeNewState(h.getState(), newConfidence, contra);
            if (!equalDouble(newConfidence, h.getConfidence()) || newState != h.getState()) {
                HypothesisState oldState = h.getState();
                double oldConf = h.getConfidence();
                h.setConfidence(newConfidence);
                h.setContradictionScore(contra);
                h.setState(newState);
                h.setLastReevaluationAt(Instant.now());
                hypothesisRepo.save(h);
                lifecycle.log(h, oldState, newState, oldConf, newConfidence, "scheduled reevaluation");

                CognitiveEventType type = newState == HypothesisState.INVALIDATED
                    ? CognitiveEventType.HYPOTHESIS_INVALIDATED
                    : CognitiveEventType.HYPOTHESIS_REINFORCED;
                eventPublisher.publish(type, h.getSymbol(), "HYPOTHESIS",
                    Map.of("hypothesisId", h.getId().toString(),
                           "oldState", oldState.name(),
                           "newState", newState.name(),
                           "confidence", newConfidence,
                           "contradiction", contra),
                    "HypothesisReevaluator", null);
                try {
                    broker.convertAndSend(WebSocketTopics.HYPOTHESES, Map.of(
                        "id", h.getId().toString(),
                        "symbol", h.getSymbol(),
                        "state", newState.name(),
                        "confidence", newConfidence));
                } catch (Exception e) { /* ignore */ }

                log.info("[HYP] {} {} -> {} conf={}",
                    h.getSymbol(), oldState, newState, String.format("%.2f", newConfidence));
            }
        }
    }

    /**
     * Blends belief-based confidence with a price-penalty factor derived from unrealized P&amp;L.
     * If the hypothesis has an open position that is losing, confidence is decayed proportionally.
     * A -1% return causes a 5% confidence decay (multiplier=5). Winning positions are not boosted.
     *
     * @param h              the hypothesis under reevaluation
     * @param beliefConf     direction-aware confidence (bullish for LONG, bearish for SHORT)
     * @return adjusted confidence in [0.0, beliefConf]
     */
    public double applyPricePenalty(TradeHypothesis h, double beliefConf) {
        List<Position> openPositions = positionRepository.findByStateIn(
            List.of(PositionState.ENTERING, PositionState.ACTIVE));

        Position position = openPositions.stream()
            .filter(p -> h.getId().equals(p.getHypothesisId()))
            .findFirst()
            .orElse(null);

        if (position == null) {
            return beliefConf;
        }

        Double unrealizedPnl = position.getUnrealizedPnl();
        Double capitalDeployed = position.getCapitalDeployed();

        if (unrealizedPnl == null || capitalDeployed == null || capitalDeployed == 0.0) {
            return beliefConf;
        }

        double returnPct = unrealizedPnl / capitalDeployed;

        if (returnPct >= 0) {
            // Winning trade — trust the belief, no boost
            return beliefConf;
        }

        // Losing trade — apply penalty: -1% loss causes 5% confidence decay
        double penalizedConf = beliefConf * (1.0 + returnPct * 5.0);
        // Clamp to [0.0, beliefConf]
        double adjustedConf = Math.max(0.0, Math.min(beliefConf, penalizedConf));

        log.info("[HYP] {} price penalty applied: returnPct={}% beliefConf={} -> adjustedConf={}",
            h.getSymbol(), String.format("%.2f", returnPct * 100), beliefConf, adjustedConf);

        return adjustedConf;
    }

    private HypothesisState computeNewState(HypothesisState current, double confidence, double contradiction) {
        if (confidence < 0.45 || contradiction > 0.5)  return HypothesisState.INVALIDATED;
        if (confidence < 0.60 || contradiction > 0.35) return HypothesisState.WEAKENING;
        if (confidence > 0.78 && contradiction < 0.20) return HypothesisState.REINFORCED;
        if (confidence >= 0.60)                        return HypothesisState.STABLE;
        return current;
    }

    private boolean equalDouble(Double a, Double b) {
        if (a == null && b == null) return true;
        if (a == null || b == null) return false;
        return Math.abs(a - b) < 0.0001;
    }
}
