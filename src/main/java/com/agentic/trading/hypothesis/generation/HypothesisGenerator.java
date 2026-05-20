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

import java.time.LocalTime;
import java.time.ZoneId;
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
    private static final double MIN_SECTOR_CONFIDENCE = 0.52;
    private static final double MAX_CONTRADICTION     = 0.30;

    private final TickerBeliefStateRepository tickerRepo;
    private final SectorBeliefStateRepository sectorRepo;
    private final MarketBeliefStateRepository marketRepo;
    private final TradeHypothesisRepository hypothesisRepo;
    private final CandleRepository candleRepository;
    private final CognitiveEventPublisher eventPublisher;
    private final SimpMessagingTemplate broker;

    private static final LocalTime MARKET_OPEN  = LocalTime.of(9, 15);
    private static final LocalTime ENTRY_CUTOFF = LocalTime.of(15, 0);

    @Scheduled(fixedRate = 60_000, initialDelay = 30_000)
    @Transactional
    public void generate() {
        LocalTime now = LocalTime.now(ZoneId.of("Asia/Kolkata"));
        log.info("[HYP] generate() fired at {}", now);
        if (now.isBefore(MARKET_OPEN) || now.isAfter(ENTRY_CUTOFF)) {
            log.info("[HYP] outside market hours ({}), skip generation", now);
            return;
        }
        MarketBeliefState market = marketRepo.findSingleton();
        if ("PANIC".equals(market.getActiveRegime())
                || "HIGH_VOLATILITY".equals(market.getActiveRegime())
                || "SIDEWAYS".equals(market.getActiveRegime())) {
            log.info("[HYP] skip generation regime={}", market.getActiveRegime());
            return;
        }
        List<HypothesisState> blocking = List.of(
            HypothesisState.CREATED, HypothesisState.REINFORCED,
            HypothesisState.STABLE, HypothesisState.WEAKENING);
        List<TickerBeliefState> candidates = tickerRepo.findByBullishConfidenceGreaterThan(MIN_TICKER_CONFIDENCE);
        log.info("[HYP] {} tickers with bullish > {}", candidates.size(), MIN_TICKER_CONFIDENCE);
        for (TickerBeliefState t : candidates) {
            if (t.getContradictionScore() > MAX_CONTRADICTION) {
                log.info("[HYP] skip {} — contradiction {} > {}", t.getSymbol(), t.getContradictionScore(), MAX_CONTRADICTION);
                continue;
            }
            if (hypothesisRepo.existsBySymbolAndStateIn(t.getSymbol(), blocking)) {
                log.info("[HYP] skip {} — active hypothesis exists", t.getSymbol());
                continue;
            }
            SectorBeliefState sector = t.getSectorName() != null
                ? sectorRepo.findBySectorName(t.getSectorName()).orElse(null) : null;
            if (sector == null || sector.getMomentumConfidence() < MIN_SECTOR_CONFIDENCE) {
                log.info("[HYP] skip {} — sector {} momentum {}", t.getSymbol(),
                    t.getSectorName(), sector == null ? "null" : String.format("%.2f < %.2f", sector.getMomentumConfidence(), MIN_SECTOR_CONFIDENCE));
                continue;
            }
            createHypothesis(t, sector, market, "LONG");
        }

        // SHORT candidates: high bearish confidence
        List<TickerBeliefState> shortCandidates = tickerRepo.findByBearishConfidenceGreaterThan(MIN_TICKER_CONFIDENCE);
        log.info("[HYP] {} tickers with bearish > {}", shortCandidates.size(), MIN_TICKER_CONFIDENCE);
        for (TickerBeliefState t : shortCandidates) {
            if (t.getContradictionScore() > MAX_CONTRADICTION) continue;
            if (hypothesisRepo.existsBySymbolAndStateIn(t.getSymbol(), blocking)) continue;
            SectorBeliefState sector = t.getSectorName() != null
                ? sectorRepo.findBySectorName(t.getSectorName()).orElse(null) : null;
            // For shorts: sector momentum should be WEAK (< 0.48 = below neutral)
            if (sector == null || sector.getMomentumConfidence() > 0.48) {
                log.info("[HYP] skip SHORT {} — sector {} momentum too strong ({})", t.getSymbol(),
                    t.getSectorName(), sector == null ? "null" : String.format("%.2f", sector.getMomentumConfidence()));
                continue;
            }
            createHypothesis(t, sector, market, "SHORT");
        }
    }

    private void createHypothesis(TickerBeliefState t, SectorBeliefState sector, MarketBeliefState market, String direction) {
        List<Candle> candles = candleRepository.findRecentBySymbol(t.getSymbol(), "5m", 5);
        double currentPrice = candles.isEmpty() ? 0.0 : candles.get(candles.size() - 1).getClose();
        if (currentPrice <= 0) {
            log.warn("[HYP] no price data for {} — skipping hypothesis", t.getSymbol());
            return;
        }
        boolean isLong = "LONG".equals(direction);
        double stopLoss = isLong ? currentPrice * 0.99 : currentPrice * 1.01;
        double target   = isLong ? currentPrice * 1.02 : currentPrice * 0.98;
        double confidence = isLong ? t.getBullishConfidence() : t.getBearishConfidence();

        String reasoning = String.format(
            "%s ticker_%s=%.2f sector_momentum=%.2f regime=%s contradiction=%.2f",
            direction, isLong ? "bullish" : "bearish", confidence,
            sector.getMomentumConfidence(), market.getActiveRegime(), t.getContradictionScore());

        TradeHypothesis h = TradeHypothesis.builder()
            .symbol(t.getSymbol())
            .direction(direction)
            .confidence(confidence)
            .expectedMovePct(2.0)
            .contradictionScore(t.getContradictionScore())
            .state(HypothesisState.CREATED)
            .supportingBeliefs(String.format(
                "[{\"source\":\"%s\",\"belief\":\"%s\",\"weight\":%.2f}," +
                "{\"source\":\"%s\",\"belief\":\"sector_momentum\",\"weight\":%.2f}]",
                t.getLastMutationReason() == null ? "?" : escape(t.getLastMutationReason()),
                isLong ? "ticker_bullish" : "ticker_bearish",
                confidence,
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
                   "direction", direction,
                   "confidence", confidence,
                   "hypothesisId", h.getId().toString(),
                   "reasoning", reasoning),
            "HypothesisGenerator", null);
        try {
            broker.convertAndSend(WebSocketTopics.HYPOTHESES, Map.of(
                "state", "CREATED", "symbol", t.getSymbol(), "id", h.getId().toString(),
                "direction", direction,
                "confidence", confidence));
        } catch (Exception e) { /* ignore */ }

        log.info("[HYP] CREATED {} {} confidence={}", direction, t.getSymbol(),
            String.format("%.2f", confidence));
    }

    private String escape(String s) { return s.replace("\"", "\\\""); }
}
