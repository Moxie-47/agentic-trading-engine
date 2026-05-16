package com.agentic.trading.hypothesis.reevaluation;

import com.agentic.trading.beliefs.entity.MarketBeliefState;
import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.MarketBeliefStateRepository;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.constant.WebSocketTopics;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.eventsourcing.publisher.CognitiveEventPublisher;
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
            double newConfidence = belief.getBullishConfidence();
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

    private HypothesisState computeNewState(HypothesisState current, double confidence, double contradiction) {
        if (confidence < 0.45 || contradiction > 0.5)  return HypothesisState.INVALIDATED;
        if (confidence < 0.60 || contradiction > 0.35) return HypothesisState.WEAKENING;
        if (confidence > 0.78 && contradiction < 0.20) return HypothesisState.REINFORCED;
        if (confidence >= 0.65 && confidence <= 0.85)  return HypothesisState.STABLE;
        return current;
    }

    private boolean equalDouble(Double a, Double b) {
        if (a == null && b == null) return true;
        if (a == null || b == null) return false;
        return Math.abs(a - b) < 0.0001;
    }
}
