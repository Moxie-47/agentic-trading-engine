package com.agentic.trading.agents.liquidity;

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
 * Reduces confidence on tickers with thin volume — moves on low volume are
 * unreliable. Compares latest 5m candle volume to the 6-bar rolling average.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class LiquidityAgent extends AbstractCognitiveAgent {

    private final TickerBeliefStateRepository tickerRepo;
    private final CandleRepository candleRepository;

    @Override public String agentId() { return "liquidity-agent"; }
    @Override public String displayName() { return "Liquidity Agent"; }

    @Override
    public Set<CognitiveEventType> subscribedEventTypes() {
        return Set.of(CognitiveEventType.CANDLE_COMPLETED);
    }

    @Override
    @Scheduled(fixedRate = 20_000, initialDelay = 27_000)
    public void evaluate() {
        if (!isWithinMarketHours()) return;
        try {
            for (TickerBeliefState t : tickerRepo.findActiveWithinHours(6)) {
                List<Candle> candles = candleRepository.findRecentBySymbol(t.getSymbol(), "5m", 6);
                if (candles.isEmpty() || isCandleStale(candles.get(candles.size() - 1), 15)) continue;
                if (candles.size() < 6) continue;
                double avg = candles.stream().mapToLong(Candle::getVolume).average().orElse(0);
                long latest = candles.get(candles.size() - 1).getVolume();
                if (avg > 0 && latest < avg * 0.4) {
                    mutateTicker(t.getSymbol(), -0.03,
                        String.format("thin volume: %d < 40%% of avg %.0f", latest, avg), null);
                }
            }
        } catch (Exception e) {
            log.warn("[{}] evaluate err: {}", agentId(), e.getMessage());
        } finally {
            cooldownManager.startCooldown(agentId());
        }
    }
}
