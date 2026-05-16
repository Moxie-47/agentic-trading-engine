package com.agentic.trading.intelligence.trigger;

import com.agentic.trading.agents.orchestration.AgentCooldownManager;
import com.agentic.trading.beliefs.entity.MarketBeliefState;
import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.MarketBeliefStateRepository;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.intelligence.search.SearchOrchestrator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Detects high-uncertainty conditions and triggers contextual searches:
 * - ticker.contradiction_score > 0.4 (per-ticker 5-min cooldown)
 * - market regime is PANIC or HIGH_VOLATILITY (10-min cooldown)
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SearchTriggerEvaluator {

    private final TickerBeliefStateRepository tickerRepo;
    private final MarketBeliefStateRepository marketRepo;
    private final SearchOrchestrator orchestrator;
    private final AgentCooldownManager cooldownManager;

    private static final double CONTRADICTION_TRIGGER = 0.4;
    private static final String COOLDOWN_PREFIX = "SEARCH_";

    @Scheduled(fixedRate = 60_000, initialDelay = 45_000)
    public void evaluate() {
        evaluateContradictions();
        evaluateRegime();
    }

    private void evaluateContradictions() {
        for (TickerBeliefState t : tickerRepo.findByContradictionScoreGreaterThan(CONTRADICTION_TRIGGER)) {
            String key = COOLDOWN_PREFIX + "TICKER_" + t.getSymbol();
            if (cooldownManager.isInCooldown(key)) continue;
            log.info("[INTEL] contradiction spike for {} (score={}) - triggering search",
                t.getSymbol(), t.getContradictionScore());
            orchestrator.triggerSearch("CONTRADICTION_SPIKE", t.getSymbol(), List.of(
                t.getSymbol() + " NSE stock news today",
                t.getSymbol() + " earnings results analyst",
                t.getSymbol() + " India market sentiment"
            ));
            cooldownManager.startCooldown(key, 300_000); // 5 min
        }
    }

    private void evaluateRegime() {
        MarketBeliefState market = marketRepo.findSingleton();
        String regime = market.getActiveRegime();
        if ("PANIC".equals(regime) || "HIGH_VOLATILITY".equals(regime)) {
            String key = COOLDOWN_PREFIX + "REGIME";
            if (cooldownManager.isInCooldown(key)) return;
            orchestrator.triggerSearch("REGIME_CHANGE", regime, List.of(
                "India stock market crash today reason",
                "NIFTY 50 fall reason " + java.time.LocalDate.now(),
                "India VIX spike cause today"
            ));
            cooldownManager.startCooldown(key, 600_000); // 10 min
        }
    }

    /** Public trigger used by REST controller. */
    public void manualTrigger(String ticker) {
        orchestrator.triggerSearch("MANUAL", ticker, List.of(
            ticker + " NSE latest news",
            ticker + " stock analysis today",
            ticker + " India market"
        ));
    }
}
