package com.agentic.trading.execution.orchestration;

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
import com.agentic.trading.execution.sizing.ConfidenceWeightedAllocator;
import com.agentic.trading.execution.sizing.RecursivePositionSizer;
import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import com.agentic.trading.hypothesis.lifecycle.HypothesisState;
import com.agentic.trading.hypothesis.repository.TradeHypothesisRepository;
import com.agentic.trading.service.MarketDataService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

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

    @Value("${trading.paper-trading:true}")
    private boolean paperTradingMode;

    @Scheduled(fixedRate = 300_000, initialDelay = 120_000)
    @Transactional
    public void evaluateEntries() {
        for (TradeHypothesis h : hypothesisRepo.findByStateIn(
            List.of(HypothesisState.REINFORCED, HypothesisState.STABLE))) {
            if (positionRepository.existsByHypothesisIdAndStateIn(h.getId(),
                List.of(PositionState.ENTERING, PositionState.ACTIVE))) continue;
            ExecutionDecision d = decisionEngine.evaluate(h);
            if ("ENTER".equals(d.getDecisionType())) enterPosition(h);
        }
    }

    @Scheduled(fixedRate = 30_000, initialDelay = 60_000)
    @Transactional
    public void monitorPositions() {
        for (Position position : positionRepository.findByStateIn(
            List.of(PositionState.ENTERING, PositionState.ACTIVE))) {
            Double price = marketDataService.getLastPrice(position.getSymbol());
            if (price == null) continue;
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
    }

    private void enterPosition(TradeHypothesis h) {
        Double entryPrice = marketDataService.getLastPrice(h.getSymbol());
        if (entryPrice == null || entryPrice <= 0) {
            log.debug("[PAPER] no price for {} - skip entry", h.getSymbol());
            return;
        }
        int quantity = sizer.sharesFor(h, entryPrice);
        if (quantity <= 0) return;

        Position position = Position.builder()
            .symbol(h.getSymbol())
            .direction(h.getDirection())
            .quantity(quantity)
            .entryPrice(entryPrice)
            .currentPrice(entryPrice)
            .stopLoss(h.getStopLossHint() != null ? h.getStopLossHint() : entryPrice * 0.99)
            .target(h.getTargetHint() != null ? h.getTargetHint() : entryPrice * 1.02)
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
        DailyRiskStats stats = riskStatsRepo.findByTradingDate(today).orElseGet(() ->
            DailyRiskStats.builder().tradingDate(today)
                .realizedPnl(0.0).unrealizedPnl(0.0).maxDrawdown(0.0)
                .positionsOpened(0).positionsClosed(0).killSwitchHit(false)
                .build());
        stats.setPositionsOpened((stats.getPositionsOpened() == null ? 0 : stats.getPositionsOpened()) + opened);
        stats.setPositionsClosed((stats.getPositionsClosed() == null ? 0 : stats.getPositionsClosed()) + closed);
        stats.setRealizedPnl((stats.getRealizedPnl() == null ? 0 : stats.getRealizedPnl()) + pnlDelta);
        riskStatsRepo.save(stats);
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
