package com.agentic.trading.agents.contradiction;

import com.agentic.trading.agents.core.AbstractCognitiveAgent;
import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.entity.Candle;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.repository.CandleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Challenges consensus: any ticker with bullish confidence above threshold
 * but recent price falling triggers a confidence reduction + a
 * CONTRADICTION_DETECTED event.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ContradictionAgent extends AbstractCognitiveAgent {

    private final TickerBeliefStateRepository tickerRepo;
    private final CandleRepository candleRepository;

    private static final double CONTRADICTION_THRESHOLD = 0.70;
    private static final double PRICE_DECLINE_THRESHOLD = -0.30;
    private static final double PULL_STRENGTH = 0.12;
    private static final int CONTRADICTION_BARS = 3;

    @Override public String agentId() { return "contradiction-agent"; }
    @Override public String displayName() { return "Contradiction Agent"; }

    @Override
    public Set<CognitiveEventType> subscribedEventTypes() {
        return Set.of(CognitiveEventType.BELIEF_MUTATED, CognitiveEventType.SECTOR_SHIFTED);
    }

    @Override
    @Scheduled(fixedRate = 30_000, initialDelay = 25_000)
    public void evaluate() {
        if (!isWithinMarketHours()) return;
        boolean anyMutated = false;
        try {
            for (TickerBeliefState t : tickerRepo.findByBullishConfidenceGreaterThan(CONTRADICTION_THRESHOLD)) {
                List<Candle> candles = candleRepository.findRecentBySymbol(t.getSymbol(), "5m", 10);
                if (candles.size() < CONTRADICTION_BARS) continue;
                double pct = pctChange(candles, CONTRADICTION_BARS);
                if (pct < PRICE_DECLINE_THRESHOLD) {
                    String reason = String.format(
                        "%s bullish=%.2f but price changed %.2f%%",
                        t.getSymbol(), t.getBullishConfidence(), pct);
                    log.warn("[{}] {}", agentId(), reason);
                    boolean notInCooldown = !cooldownManager.isInCooldown(agentId());
                    if (notInCooldown) {
                        mutateTicker(t.getSymbol(), -PULL_STRENGTH * 1.5,
                            "Contradiction: high confidence but declining price", null);
                        eventPublisher.publish(CognitiveEventType.CONTRADICTION_DETECTED,
                            t.getSymbol(), "TICKER",
                            Map.of("symbol", t.getSymbol(),
                                   "bullishConfidence", t.getBullishConfidence(),
                                   "priceChangePct", pct,
                                   "reasoning", reason),
                            agentId(), null);
                        anyMutated = true;
                    }
                }
            }
        } catch (Exception e) {
            log.warn("[{}] evaluate err: {}", agentId(), e.getMessage());
        }
        if (anyMutated) {
            cooldownManager.startCooldown(agentId());
        }
    }

    private double pctChange(List<Candle> candles, int bars) {
        if (candles.size() < bars) return 0.0;
        double oldP = candles.get(candles.size() - bars).getClose();
        double now = candles.get(candles.size() - 1).getClose();
        if (oldP == 0) return 0.0;
        return ((now - oldP) / oldP) * 100;
    }
}
