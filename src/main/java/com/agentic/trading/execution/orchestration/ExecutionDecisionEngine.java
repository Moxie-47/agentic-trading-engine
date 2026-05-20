package com.agentic.trading.execution.orchestration;

import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.eventsourcing.publisher.CognitiveEventPublisher;
import com.agentic.trading.execution.entity.ExecutionDecision;
import com.agentic.trading.execution.lifecycle.PositionState;
import com.agentic.trading.execution.repository.ExecutionDecisionRepository;
import com.agentic.trading.execution.repository.PositionRepository;
import com.agentic.trading.execution.safety.KillSwitchService;
import com.agentic.trading.execution.safety.RecursiveRiskLimiter;
import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import com.agentic.trading.hypothesis.lifecycle.HypothesisState;
import com.agentic.trading.kite.TickerFeedGuard;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Eight blocking checks for a hypothesis entry:
 *   1. Kill switch active
 *   2. Ticker feed lost (no live prices)
 *   3. Daily loss limit hit
 *   4. Max concurrent positions reached
 *   5. Hypothesis confidence below threshold
 *   6. Contradiction score too high
 *   7. Hypothesis state not REINFORCED/STABLE
 *   8. Sector over-concentrated (2 per sector cap)
 *   9. Sector on stop-out cooldown (default 30 min after a stop-loss close)
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ExecutionDecisionEngine {

    private final KillSwitchService killSwitchService;
    private final RecursiveRiskLimiter riskLimiter;
    private final PositionRepository positionRepository;
    private final ExecutionDecisionRepository decisionRepository;
    private final TickerBeliefStateRepository tickerRepo;
    private final CognitiveEventPublisher eventPublisher;
    private final TickerFeedGuard feedGuard;

    @Value("${trading.max-positions:5}")
    private int maxPositions;

    @Value("${trading.belief.min-confidence:0.05}")
    private double minBeliefConfidence;

    private static final double MIN_EXECUTION_CONFIDENCE = 0.72;
    private static final double MAX_CONTRADICTION = 0.30;

    @Transactional
    public ExecutionDecision evaluate(TradeHypothesis h) {
        if (killSwitchService.isTripped()) return block(h, "Kill switch: " + killSwitchService.getTripReason());
        if (feedGuard.isFeedLost()) return block(h, "Ticker feed lost — no live prices");
        if (riskLimiter.isDailyLossLimitHit()) return block(h, "Daily loss limit reached");

        long open = positionRepository.countByStateIn(
            List.of(PositionState.ENTERING, PositionState.ACTIVE));
        if (open >= maxPositions) return block(h, "Max positions (" + maxPositions + ") reached");

        if (h.getConfidence() == null || h.getConfidence() < MIN_EXECUTION_CONFIDENCE) {
            return block(h, "Confidence " + h.getConfidence() + " < " + MIN_EXECUTION_CONFIDENCE);
        }
        if (h.getContradictionScore() != null && h.getContradictionScore() > MAX_CONTRADICTION) {
            return block(h, "Contradiction " + h.getContradictionScore() + " > " + MAX_CONTRADICTION);
        }
        if (h.getState() != HypothesisState.REINFORCED && h.getState() != HypothesisState.STABLE) {
            return block(h, "Hypothesis state " + h.getState() + " not executable");
        }
        TickerBeliefState t = tickerRepo.findBySymbol(h.getSymbol()).orElse(null);
        if (t != null && riskLimiter.sectorOverConcentrated(t.getSectorName())) {
            return block(h, "Sector " + t.getSectorName() + " over-concentrated (2 cap)");
        }
        if (t != null && riskLimiter.isSectorOnCooldown(t.getSectorName())) {
            return block(h, "Sector " + t.getSectorName() + " on stop-out cooldown");
        }
        return allow(h);
    }

    private ExecutionDecision allow(TradeHypothesis h) {
        ExecutionDecision d = ExecutionDecision.builder()
            .decisionType("ENTER")
            .symbol(h.getSymbol())
            .hypothesisId(h.getId())
            .confidence(h.getConfidence())
            .reasoning("All checks passed")
            .build();
        decisionRepository.save(d);
        eventPublisher.publish(CognitiveEventType.EXECUTION_DECIDED, h.getSymbol(), "EXECUTION",
            Map.of("decision", "ENTER", "symbol", h.getSymbol(), "confidence", h.getConfidence()),
            "ExecutionDecisionEngine", null);
        return d;
    }

    private ExecutionDecision block(TradeHypothesis h, String why) {
        log.debug("[EXEC] BLOCKED {} - {}", h.getSymbol(), why);
        ExecutionDecision d = ExecutionDecision.builder()
            .decisionType("BLOCKED")
            .symbol(h.getSymbol())
            .hypothesisId(h.getId())
            .confidence(h.getConfidence())
            .blockingReason(why)
            .build();
        decisionRepository.save(d);
        return d;
    }
}
