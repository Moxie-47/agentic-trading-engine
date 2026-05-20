package com.agentic.trading.agents.volatility;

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
import java.util.Set;

/**
 * Reduces ticker confidence when recent candle wick range (high-low)
 * relative to close exceeds 2% — high intra-bar volatility is noise.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class VolatilityAgent extends AbstractCognitiveAgent {

    private final TickerBeliefStateRepository tickerRepo;
    private final CandleRepository candleRepository;

    @Override public String agentId() { return "volatility-agent"; }
    @Override public String displayName() { return "Volatility Agent"; }

    @Override
    public Set<CognitiveEventType> subscribedEventTypes() {
        return Set.of(CognitiveEventType.CANDLE_COMPLETED);
    }

    @Override
    @Scheduled(fixedRate = 15_000, initialDelay = 22_000)
    public void evaluate() {
        if (!isWithinMarketHours()) return;
        try {
            for (TickerBeliefState t : tickerRepo.findActiveWithinHours(6)) {
                List<Candle> candles = candleRepository.findRecentBySymbol(t.getSymbol(), "5m", 6);
                if (candles.isEmpty() || isCandleStale(candles.get(candles.size() - 1), 15)) continue;
                if (candles.size() < 3) continue;
                double avgRange = candles.stream()
                    .filter(c -> c.getClose() != null && c.getClose() != 0)
                    .mapToDouble(c -> (c.getHigh() - c.getLow()) / c.getClose() * 100)
                    .average().orElse(0.0);
                if (avgRange > 2.0) {
                    mutateTicker(t.getSymbol(), -0.04,
                        String.format("high intra-bar range %.2f%%", avgRange), null);
                }
            }
        } catch (Exception e) {
            log.warn("[{}] evaluate err: {}", agentId(), e.getMessage());
        } finally {
            cooldownManager.startCooldown(agentId());
        }
    }
}
