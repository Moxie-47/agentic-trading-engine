package com.agentic.trading.agents.market;

import com.agentic.trading.agents.core.AbstractCognitiveAgent;
import com.agentic.trading.beliefs.entity.MarketBeliefState;
import com.agentic.trading.beliefs.repository.MarketBeliefStateRepository;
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
 * Detects market regime from NIFTY 5m candles + VIX level.
 * Regimes: TRENDING_UP, TRENDING_DOWN, SIDEWAYS, HIGH_VOLATILITY, PANIC.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class MarketRegimeAgent extends AbstractCognitiveAgent {

    private final CandleRepository candleRepository;
    private final MarketBeliefStateRepository marketRepo;

    @Override public String agentId() { return "market-regime-agent"; }
    @Override public String displayName() { return "Market Regime Agent"; }

    @Override
    public Set<CognitiveEventType> subscribedEventTypes() {
        return Set.of(CognitiveEventType.CANDLE_COMPLETED, CognitiveEventType.TICK_RECEIVED);
    }

    @Override
    @Scheduled(fixedRateString = "${trading.agents.evaluation-interval-ms:5000}",
               initialDelay = 15000)
    public void evaluate() {
        if (!isWithinMarketHours()) return;
        try {
            List<Candle> niftyCandles = candleRepository.findRecentBySymbol("NIFTY50", "5m", 20);
            if (niftyCandles.size() < 5) return;
            if (isCandleStale(niftyCandles.get(niftyCandles.size() - 1), 15)) {
                log.warn("[{}] NIFTY50 candle is stale — skipping evaluation", agentId());
                return;
            }

            MarketBeliefState current = marketRepo.findSingleton();
            String regime = detectRegime(niftyCandles, current.getIndiaVixLevel());
            double bullishDelta = computeBullishDelta(regime);

            if (!regime.equals(current.getActiveRegime())) {
                String oldRegime = current.getActiveRegime();
                current.setActiveRegime(regime);
                marketRepo.save(current);
                eventPublisher.publish(CognitiveEventType.REGIME_CHANGED,
                    "MARKET", "MARKET",
                    Map.of("oldRegime", oldRegime, "newRegime", regime),
                    agentId(), null);
                log.info("[{}] regime {} -> {}", agentId(), oldRegime, regime);
            }

            if (Math.abs(bullishDelta) > 0.005) {
                mutateMarket(bullishDelta, "Regime: " + regime, null);
            }
        } catch (Exception e) {
            log.warn("[{}] evaluate err: {}", agentId(), e.getMessage());
        } finally {
            cooldownManager.startCooldown(agentId());
        }
    }

    private String detectRegime(List<Candle> candles, Double vix) {
        double recent = pctChange(candles, 5);
        double longer = pctChange(candles, Math.min(20, candles.size()));
        if (vix != null && vix > 25) return "PANIC";
        if (vix != null && vix > 18) return "HIGH_VOLATILITY";
        if (recent > 0.5 && longer > 0.3) return "TRENDING_UP";
        if (recent < -0.5 && longer < -0.3) return "TRENDING_DOWN";
        return "SIDEWAYS";
    }

    private double computeBullishDelta(String regime) {
        return switch (regime) {
            case "TRENDING_UP"     -> +0.08;
            case "TRENDING_DOWN"   -> -0.08;
            case "PANIC"           -> -0.15;
            case "HIGH_VOLATILITY" -> -0.05;
            default                -> 0.0;
        };
    }

    private double pctChange(List<Candle> candles, int bars) {
        if (candles.size() < bars) return 0.0;
        double oldP = candles.get(candles.size() - bars).getClose();
        double now = candles.get(candles.size() - 1).getClose();
        if (oldP == 0) return 0.0;
        return ((now - oldP) / oldP) * 100;
    }
}
