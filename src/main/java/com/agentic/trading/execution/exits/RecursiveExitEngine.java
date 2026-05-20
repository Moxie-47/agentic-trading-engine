package com.agentic.trading.execution.exits;

import com.agentic.trading.beliefs.entity.MarketBeliefState;
import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.MarketBeliefStateRepository;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.execution.entity.Position;
import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import com.agentic.trading.hypothesis.lifecycle.HypothesisState;
import com.agentic.trading.hypothesis.repository.TradeHypothesisRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.time.ZoneId;

/**
 * Eight exit checks in priority order:
 *   1. Hard stop loss hit
 *   2. Hard target hit
 *   3. Hypothesis invalidated
 *   4. Contradiction spike (>0.5)
 *   5. Bullish confidence collapsed (<0.40 for LONG)
 *   6. Market regime PANIC
 *   7. Time-based: after 15:15 IST
 *   8. HIGH_VOLATILITY regime — exits existing positions
 * All price-based checks (1, 2, 5) apply symmetrically to both LONG and SHORT.
 * Trailing stop is managed by DynamicStopEngine via stopLoss ratchet (check 1 fires).
 */
@Service
@RequiredArgsConstructor
public class RecursiveExitEngine {

    private final TradeHypothesisRepository hypothesisRepo;
    private final TickerBeliefStateRepository tickerRepo;
    private final MarketBeliefStateRepository marketRepo;

    public ExitDecision evaluate(Position position, double currentPrice) {
        boolean isLong = "LONG".equalsIgnoreCase(position.getDirection());

        if (isLong && currentPrice <= position.getStopLoss()) {
            return ExitDecision.exit("Hard stop loss: " + currentPrice + " <= " + position.getStopLoss());
        }
        if (!isLong && currentPrice >= position.getStopLoss()) {
            return ExitDecision.exit("Hard stop loss (SHORT): " + currentPrice + " >= " + position.getStopLoss());
        }
        if (isLong && currentPrice >= position.getTarget()) {
            return ExitDecision.exit("Target reached: " + currentPrice + " >= " + position.getTarget());
        }
        if (!isLong && currentPrice <= position.getTarget()) {
            return ExitDecision.exit("Target reached (SHORT): " + currentPrice + " <= " + position.getTarget());
        }
        if (position.getHypothesisId() != null) {
            TradeHypothesis h = hypothesisRepo.findById(position.getHypothesisId()).orElse(null);
            if (h != null && h.getState() == HypothesisState.INVALIDATED) {
                return ExitDecision.exit("Hypothesis invalidated: " + h.getInvalidationReason());
            }
        }
        TickerBeliefState belief = tickerRepo.findBySymbol(position.getSymbol()).orElse(null);
        if (belief != null && belief.getContradictionScore() != null
            && belief.getContradictionScore() > 0.5) {
            return ExitDecision.exit("Contradiction spike: " + belief.getContradictionScore());
        }
        if (belief != null && isLong && belief.getBullishConfidence() != null
            && belief.getBullishConfidence() < 0.40) {
            return ExitDecision.exit("Bullish collapsed to " + belief.getBullishConfidence());
        }
        if (belief != null && !isLong && belief.getBearishConfidence() != null
            && belief.getBearishConfidence() < 0.40) {
            return ExitDecision.exit("Bearish collapsed to " + belief.getBearishConfidence());
        }
        MarketBeliefState market = marketRepo.findSingleton();
        if ("PANIC".equals(market.getActiveRegime())) {
            return ExitDecision.exit("Market regime PANIC");
        }
        if ("HIGH_VOLATILITY".equals(market.getActiveRegime())) {
            return ExitDecision.exit("Market regime HIGH_VOLATILITY — closing existing positions");
        }
        LocalTime now = LocalTime.now(ZoneId.of("Asia/Kolkata"));
        if (now.isAfter(LocalTime.of(15, 15))) {
            return ExitDecision.exit("Time-based exit (market closing)");
        }
        // Trailing stop is handled by DynamicStopEngine, which ratchets position.stopLoss.
        // Checks #1 and #2 above fire when price crosses the ratcheted stop.
        return ExitDecision.hold();
    }
}
