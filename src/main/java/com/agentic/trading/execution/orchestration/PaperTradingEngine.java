package com.agentic.trading.execution.orchestration;

import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.constant.WebSocketTopics;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.eventsourcing.publisher.CognitiveEventPublisher;
import com.agentic.trading.execution.entity.DailyRiskStats;
import com.agentic.trading.execution.entity.ExecutionDecision;
import com.agentic.trading.execution.entity.Position;
import com.agentic.trading.execution.exits.DynamicStopEngine;
import com.agentic.trading.execution.exits.ExitDecision;
import com.agentic.trading.execution.exits.RecursiveExitEngine;
import com.agentic.trading.execution.lifecycle.PositionState;
import com.agentic.trading.execution.repository.DailyRiskStatsRepository;
import com.agentic.trading.execution.repository.PositionRepository;
import com.agentic.trading.execution.safety.RecursiveRiskLimiter;
import com.agentic.trading.execution.sizing.ConfidenceWeightedAllocator;
import com.agentic.trading.execution.sizing.RecursivePositionSizer;
import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import com.agentic.trading.hypothesis.lifecycle.HypothesisState;
import com.agentic.trading.hypothesis.repository.TradeHypothesisRepository;
import com.agentic.trading.kite.TickerFeedGuard;
import com.agentic.trading.service.MarketDataService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Lazy;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Paper trading runtime.
 *   - Entry evaluator: every 5 min. Scans REINFORCED/STABLE hypotheses,
 *     asks ExecutionDecisionEngine, opens paper positions.
 *   - Position monitor: every 30 s. Updates current_price + unrealized P&L,
 *     runs RecursiveExitEngine, closes positions when an exit fires.
 *
 * Live mode is gated by trading.paper-trading=true (default). Until live
 * brokerage wiring is added, "paper" is the only execution path.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PaperTradingEngine {

    private final PositionRepository positionRepository;
    private final TradeHypothesisRepository hypothesisRepo;
    private final ExecutionDecisionEngine decisionEngine;
    private final RecursiveExitEngine exitEngine;
    private final DynamicStopEngine dynamicStop;
    private final ConfidenceWeightedAllocator allocator;
    private final RecursivePositionSizer sizer;
    private final MarketDataService marketDataService;
    private final CognitiveEventPublisher eventPublisher;
    private final DailyRiskStatsRepository riskStatsRepo;
    private final SimpMessagingTemplate broker;
    private final TickerFeedGuard feedGuard;
    private final RecursiveRiskLimiter riskLimiter;
    private final TickerBeliefStateRepository tickerBeliefRepo;

    /** Self-injection for transactional self-invocation; required so
     *  enterIfFresh runs in its own REQUIRES_NEW transaction even when called
     *  from a method on this same bean. */
    @Autowired @Lazy
    private PaperTradingEngine self;

    @Value("${trading.paper-trading:true}")
    private boolean paperTradingMode;

    @Scheduled(fixedRate = 60_000, initialDelay = 60_000)
    public void evaluateEntries() {
        LocalTime now = LocalTime.now(ZoneId.of("Asia/Kolkata"));
        if (now.isBefore(LocalTime.of(9, 15)) || now.isAfter(LocalTime.of(15, 0))) return;
        for (TradeHypothesis h : hypothesisRepo.findByStateIn(
            List.of(HypothesisState.REINFORCED, HypothesisState.STABLE))) {
            self.enterIfFresh(h.getId());
        }
    }

    /**
     * Per-hypothesis entry attempt in its own transaction. The partial unique
     * index ux_positions_open_hypothesis (V15) guarantees no two open positions
     * for the same hypothesis; the DataIntegrityViolationException catch handles
     * the concurrent-evaluate race.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void enterIfFresh(UUID hypothesisId) {
        TradeHypothesis h = hypothesisRepo.findById(hypothesisId).orElse(null);
        if (h == null) return;
        if (h.getState() != HypothesisState.REINFORCED && h.getState() != HypothesisState.STABLE) return;
        if (positionRepository.existsByHypothesisIdAndStateIn(h.getId(),
            List.of(PositionState.ENTERING, PositionState.ACTIVE))) return;
        ExecutionDecision d = decisionEngine.evaluate(h);
        if (!"ENTER".equals(d.getDecisionType())) return;
        try {
            enterPosition(h);
        } catch (DataIntegrityViolationException race) {
            log.debug("[PAPER] lost entry race for hypothesis {} (open position already exists)",
                h.getId());
        }
    }

    @Scheduled(fixedRate = 30_000, initialDelay = 60_000)
    public void monitorPositions() {
        if (feedGuard.isFeedLost()) {
            log.warn("[PAPER] feed lost — skipping position monitor cycle to avoid stale-price exits");
            return;
        }
        for (Position position : positionRepository.findByStateIn(
            List.of(PositionState.ENTERING, PositionState.ACTIVE))) {
            try {
                self.monitorSinglePosition(position.getId());
            } catch (Exception e) {
                log.warn("[PAPER] error monitoring position {} {}: {}",
                    position.getSymbol(), position.getId(), e.getMessage());
            }
        }
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void monitorSinglePosition(UUID positionId) {
        Position position = positionRepository.findById(positionId).orElse(null);
        if (position == null) return;
        if (position.getState() != PositionState.ENTERING && position.getState() != PositionState.ACTIVE) return;
        Double price = marketDataService.getLastPrice(position.getSymbol());
        if (price == null) return;
        position.setCurrentPrice(price);
        double pnl = computeUnrealized(position, price);
        position.setUnrealizedPnl(pnl);
        position.setState(PositionState.ACTIVE);
        dynamicStop.update(position, price);

        ExitDecision exit = exitEngine.evaluate(position, price);
        if (exit.isShouldExit()) {
            closePosition(position, price, exit.getReason());
        } else {
            positionRepository.save(position);
        }
    }

    private void enterPosition(TradeHypothesis h) {
        Double entryPrice = marketDataService.getLastPrice(h.getSymbol());
        if (entryPrice == null || entryPrice <= 0) {
            log.warn("[PAPER] no price for {} - skip entry (price={})", h.getSymbol(), entryPrice);
            return;
        }
        int quantity = sizer.sharesFor(h, entryPrice);
        if (quantity <= 0) {
            log.warn("[PAPER] zero quantity for {} entry @ {} (capital sizing returned 0)",
                h.getSymbol(), entryPrice);
            return;
        }

        Position position = Position.builder()
            .symbol(h.getSymbol())
            .direction(h.getDirection())
            .quantity(quantity)
            .entryPrice(entryPrice)
            .currentPrice(entryPrice)
            .stopLoss(computeStopLoss(h, entryPrice))
            .target(computeTarget(h, entryPrice))
            .state(PositionState.ACTIVE)
            .hypothesisId(h.getId())
            .capitalDeployed(quantity * entryPrice)
            .entryConfidence(h.getConfidence())
            .entryReason(h.getCreationReason())
            .isPaperTrade(paperTradingMode)
            .openedAt(Instant.now())
            .unrealizedPnl(0.0)
            .build();
        positionRepository.save(position);
        bumpRisk(1, 0, 0.0);

        eventPublisher.publish(CognitiveEventType.POSITION_OPENED, h.getSymbol(), "EXECUTION",
            Map.of("symbol", h.getSymbol(), "quantity", quantity,
                   "entryPrice", entryPrice,
                   "capitalDeployed", position.getCapitalDeployed(),
                   "isPaper", paperTradingMode),
            "PaperTradingEngine", null);

        wsPush(position, "OPENED");
        log.info("[PAPER] ENTERED {} x {} @ {} cap={}",
            h.getSymbol(), quantity, entryPrice, position.getCapitalDeployed());
    }

    private double computeStopLoss(TradeHypothesis h, double entryPrice) {
        boolean isLong = "LONG".equalsIgnoreCase(h.getDirection());
        double hint = h.getStopLossHint() != null ? h.getStopLossHint() : 0;
        // Use hint only if it is within 3% of actual entry (not stale)
        if (hint > 0 && Math.abs(hint - entryPrice) / entryPrice < 0.03) {
            return hint;
        }
        return isLong ? entryPrice * 0.99 : entryPrice * 1.01;
    }

    private double computeTarget(TradeHypothesis h, double entryPrice) {
        boolean isLong = "LONG".equalsIgnoreCase(h.getDirection());
        double hint = h.getTargetHint() != null ? h.getTargetHint() : 0;
        if (hint > 0 && Math.abs(hint - entryPrice) / entryPrice < 0.05) {
            return hint;
        }
        return isLong ? entryPrice * 1.02 : entryPrice * 0.98;
    }

    private void closePosition(Position p, double exitPrice, String reason) {
        boolean isLong = "LONG".equalsIgnoreCase(p.getDirection());
        double pnl = isLong
            ? (exitPrice - p.getEntryPrice()) * p.getQuantity()
            : (p.getEntryPrice() - exitPrice) * p.getQuantity();
        p.setExitPrice(exitPrice);
        p.setRealizedPnl(pnl);
        p.setExitReason(reason);
        p.setState(reason != null && reason.startsWith("Hard stop") ? PositionState.STOPPED_OUT : PositionState.CLOSED);
        p.setClosedAt(Instant.now());
        if (reason != null && reason.startsWith("Hard stop")) {
            TickerBeliefState belief = tickerBeliefRepo.findBySymbol(p.getSymbol()).orElse(null);
            if (belief != null && belief.getSectorName() != null) {
                riskLimiter.recordSectorStopOut(belief.getSectorName());
            }
        }
        positionRepository.save(p);
        bumpRisk(0, 1, pnl);

        eventPublisher.publish(CognitiveEventType.POSITION_CLOSED, p.getSymbol(), "EXECUTION",
            Map.of("symbol", p.getSymbol(),
                   "pnl", pnl,
                   "exitPrice", exitPrice,
                   "reason", reason == null ? "" : reason),
            "PaperTradingEngine", null);

        wsPush(p, "CLOSED");
        log.info("[PAPER] CLOSED {} @ {} pnl={} reason={}",
            p.getSymbol(), exitPrice, String.format("%.2f", pnl), reason);
    }

    private double computeUnrealized(Position p, double price) {
        if (p.getEntryPrice() == null) return 0;
        boolean isLong = "LONG".equalsIgnoreCase(p.getDirection());
        return isLong
            ? (price - p.getEntryPrice()) * p.getQuantity()
            : (p.getEntryPrice() - price) * p.getQuantity();
    }

    private void bumpRisk(int opened, int closed, double pnlDelta) {
        LocalDate today = LocalDate.now();
        // Ensure the row exists before atomic update
        riskStatsRepo.findByTradingDate(today).orElseGet(() -> riskStatsRepo.save(
            DailyRiskStats.builder().tradingDate(today)
                .realizedPnl(0.0).unrealizedPnl(0.0).maxDrawdown(0.0)
                .positionsOpened(0).positionsClosed(0).killSwitchHit(false)
                .build()));
        riskStatsRepo.atomicBump(today, pnlDelta, opened, closed);
    }

    private void wsPush(Position p, String stateLabel) {
        try {
            broker.convertAndSend(WebSocketTopics.POSITIONS, Map.of(
                "id", p.getId().toString(),
                "symbol", p.getSymbol(),
                "state", stateLabel,
                "qty", p.getQuantity(),
                "entryPrice", p.getEntryPrice(),
                "currentPrice", p.getCurrentPrice() == null ? 0 : p.getCurrentPrice(),
                "unrealizedPnl", p.getUnrealizedPnl() == null ? 0 : p.getUnrealizedPnl()
            ));
        } catch (Exception e) { /* ignore */ }
    }
}
