package com.agentic.trading.portfolio.analytics;

import com.agentic.trading.beliefs.repository.MarketBeliefStateRepository;
import com.agentic.trading.execution.entity.Position;
import com.agentic.trading.execution.lifecycle.PositionState;
import com.agentic.trading.execution.repository.PositionRepository;
import com.agentic.trading.portfolio.entity.PerformanceRecord;
import com.agentic.trading.portfolio.repository.PerformanceRecordRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

/**
 * Computes daily realized PnL stats at 15:30 IST. Saves one
 * PerformanceRecord per trading day; idempotent if re-run via @Scheduled.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PortfolioMetricsService {

    private final PositionRepository positionRepository;
    private final PerformanceRecordRepository performanceRepo;
    private final MarketBeliefStateRepository marketRepo;

    @Scheduled(cron = "0 30 15 * * MON-FRI", zone = "Asia/Kolkata")
    @Transactional
    public void computeDailyMetrics() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        Instant dayStart = today.atStartOfDay(ZoneId.of("Asia/Kolkata")).toInstant();
        List<Position> closedToday = positionRepository
            .findByStateAndClosedAtAfter(PositionState.CLOSED, dayStart);
        closedToday.addAll(positionRepository
            .findByStateAndClosedAtAfter(PositionState.STOPPED_OUT, dayStart));

        if (closedToday.isEmpty()) {
            log.info("[METRICS] no closed positions today");
            return;
        }
        double realized = closedToday.stream()
            .mapToDouble(p -> p.getRealizedPnl() == null ? 0 : p.getRealizedPnl()).sum();
        long wins = closedToday.stream()
            .filter(p -> p.getRealizedPnl() != null && p.getRealizedPnl() > 0).count();
        long losses = closedToday.size() - wins;
        double avgWin = closedToday.stream()
            .filter(p -> p.getRealizedPnl() != null && p.getRealizedPnl() > 0)
            .mapToDouble(Position::getRealizedPnl).average().orElse(0);
        double avgLoss = closedToday.stream()
            .filter(p -> p.getRealizedPnl() != null && p.getRealizedPnl() < 0)
            .mapToDouble(Position::getRealizedPnl).average().orElse(0);
        double grossProfit = closedToday.stream()
            .filter(p -> p.getRealizedPnl() != null && p.getRealizedPnl() > 0)
            .mapToDouble(Position::getRealizedPnl).sum();
        double grossLoss = Math.abs(closedToday.stream()
            .filter(p -> p.getRealizedPnl() != null && p.getRealizedPnl() < 0)
            .mapToDouble(Position::getRealizedPnl).sum());
        double pf = grossLoss > 0 ? grossProfit / grossLoss : grossProfit > 0 ? 99.0 : 0.0;

        PerformanceRecord rec = performanceRepo.findByTradingDate(today)
            .orElseGet(() -> PerformanceRecord.builder().tradingDate(today).realizedPnl(0.0).build());
        rec.setRealizedPnl(realized);
        rec.setTradesCount(closedToday.size());
        rec.setWinCount((int) wins);
        rec.setLossCount((int) losses);
        rec.setAvgWin(avgWin);
        rec.setAvgLoss(avgLoss);
        rec.setProfitFactor(pf);
        rec.setMarketRegime(marketRepo.findSingleton().getActiveRegime());
        performanceRepo.save(rec);

        log.info("[METRICS] day complete pnl={} wins={} losses={} PF={}",
            String.format("%.2f", realized), wins, losses, String.format("%.2f", pf));
    }
}
