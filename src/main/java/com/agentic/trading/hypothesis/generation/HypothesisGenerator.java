package com.agentic.trading.hypothesis.generation;

import com.agentic.trading.beliefs.entity.MarketBeliefState;
import com.agentic.trading.beliefs.entity.SectorBeliefState;
import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.MarketBeliefStateRepository;
import com.agentic.trading.beliefs.repository.SectorBeliefStateRepository;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.constant.WebSocketTopics;
import com.agentic.trading.entity.Candle;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.eventsourcing.publisher.CognitiveEventPublisher;
import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import com.agentic.trading.hypothesis.lifecycle.HypothesisState;
import com.agentic.trading.hypothesis.repository.TradeHypothesisRepository;
import com.agentic.trading.repository.CandleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Generates LONG hypotheses when a ticker's conviction is high, its sector is
 * supportive, contradictions are low, and the market regime isn't hostile.
 * Runs every 5 min. Never re-creates while an active hypothesis exists for
 * the same symbol.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class HypothesisGenerator {

    private static final double MIN_TICKER_CONFIDENCE = 0.72;
    private static final double MIN_SECTOR_CONFIDENCE = 0.60;
    private static final double MAX_CONTRADICTION     = 0.30;

    private final TickerBeliefStateRepository tickerRepo;
    private final SectorBeliefStateRepository sectorRepo;
    private final MarketBeliefStateRepository marketRepo;
    private final TradeHypothesisRepository hypothesisRepo;
    private final CandleRepository candleRepository;
    private final CognitiveEventPublisher eventPublisher;
    private final SimpMessagingTemplate broker;

    @Scheduled(fixedRate = 300_000, initialDelay = 60_000)
    @Transactional
    public void generate() {
        MarketBeliefState market = marketRepo.findSingleton();
        if ("PANIC".equals(market.getActiveRegime()) || "HIGH_VOLATILITY".equals(market.getActiveRegime())) {
            log.debug("[HYP] skip generation regime={}", market.getActiveRegime());
            return;
        }
        List<HypothesisState> blocking = List.of(
            HypothesisState.CREATED, HypothesisState.REINFORCED,
            HypothesisState.STABLE, HypothesisState.WEAKENING);
        for (TickerBeliefState t : tickerRepo.findByBullishConfidenceGreaterThan(MIN_TICKER_CONFIDENCE)) {
            if (t.getContradictionScore() > MAX_CONTRADICTION) continue;
            if (hypothesisRepo.existsBySymbolAndStateIn(t.getSymbol(), blocking)) continue;
            SectorBeliefState sector = t.getSectorName() != null
                ? sectorRepo.findBySectorName(t.getSectorName()).orElse(null) : null;
            if (sector == null || sector.getMomentumConfidence() < MIN_SECTOR_CONFIDENCE) continue;
            createHypothesis(t, sector, market);
        }
    }

    private void createHypothesis(TickerBeliefState t, SectorBeliefState sector, MarketBeliefState market) {
        List<Candle> candles = candleRepository.findRecentBySymbol(t.getSymbol(), "5m", 5);
        double currentPrice = candles.isEmpty() ? 0.0 : candles.get(candles.size() - 1).getClose();
        double stopLoss = currentPrice > 0 ? currentPrice * 0.99 : 0;
        double target = currentPrice > 0 ? currentPrice * 1.02 : 0;

        String reasoning = String.format(
            "ticker_bullish=%.2f sector_momentum=%.2f regime=%s contradiction=%.2f",
            t.getBullishConfidence(), sector.getMomentumConfidence(),
            market.getActiveRegime(), t.getContradictionScore());

        TradeHypothesis h = TradeHypothesis.builder()
            .symbol(t.getSymbol())
            .direction("LONG")
            .confidence(t.getBullishConfidence())
            .expectedMovePct(2.0)
            .contradictionScore(t.getContradictionScore())
            .state(HypothesisState.CREATED)
            .supportingBeliefs(String.format(
                "[{\"source\":\"%s\",\"belief\":\"ticker_bullish\",\"weight\":%.2f}," +
                "{\"source\":\"%s\",\"belief\":\"sector_momentum\",\"weight\":%.2f}]",
                t.getLastMutationReason() == null ? "?" : escape(t.getLastMutationReason()),
                t.getBullishConfidence(),
                sector.getSectorName(),
                sector.getMomentumConfidence()))
            .invalidatingSignals("[]")
            .entryPriceHint(currentPrice)
            .stopLossHint(stopLoss)
            .targetHint(target)
            .expectedHorizon("2h")
            .creationReason(reasoning)
            .build();
        hypothesisRepo.save(h);

        eventPublisher.publish(CognitiveEventType.HYPOTHESIS_CREATED,
            t.getSymbol(), "HYPOTHESIS",
            Map.of("symbol", t.getSymbol(),
                   "direction", "LONG",
                   "confidence", t.getBullishConfidence(),
                   "hypothesisId", h.getId().toString(),
                   "reasoning", reasoning),
            "HypothesisGenerator", null);
        try {
            broker.convertAndSend(WebSocketTopics.HYPOTHESES, Map.of(
                "state", "CREATED", "symbol", t.getSymbol(), "id", h.getId().toString(),
                "confidence", t.getBullishConfidence()));
        } catch (Exception e) { /* ignore */ }

        log.info("[HYP] CREATED {} confidence={}", t.getSymbol(),
            String.format("%.2f", t.getBullishConfidence()));
    }

    private String escape(String s) { return s.replace("\"", "\\\""); }
}
