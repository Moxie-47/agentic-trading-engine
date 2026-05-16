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
 *   7. Time-based: after 15:20 IST
 *   8. Trailing stop after +1% profit (0.5% trail)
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
        if (isLong && currentPrice >= position.getTarget()) {
            return ExitDecision.exit("Target reached: " + currentPrice + " >= " + position.getTarget());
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
        MarketBeliefState market = marketRepo.findSingleton();
        if ("PANIC".equals(market.getActiveRegime())) {
            return ExitDecision.exit("Market regime PANIC");
        }
        LocalTime now = LocalTime.now(ZoneId.of("Asia/Kolkata"));
        if (now.isAfter(LocalTime.of(15, 20))) {
            return ExitDecision.exit("Time-based exit (market closing)");
        }
        if (position.getEntryPrice() != null && position.getEntryPrice() > 0) {
            double profitPct = ((currentPrice - position.getEntryPrice()) / position.getEntryPrice()) * 100;
            if (isLong && profitPct > 1.0) {
                double trailingStop = currentPrice * 0.995;
                if (currentPrice <= trailingStop) {
                    return ExitDecision.exit("Trailing stop at " + trailingStop);
                }
            }
        }
        return ExitDecision.hold();
    }
}
