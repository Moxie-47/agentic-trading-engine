package com.agentic.trading.execution.safety;

import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.execution.lifecycle.PositionState;
import com.agentic.trading.execution.repository.DailyRiskStatsRepository;
import com.agentic.trading.execution.repository.PositionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class RecursiveRiskLimiter {

    private final PositionRepository positionRepository;
    private final TickerBeliefStateRepository tickerRepo;
    private final DailyRiskStatsRepository riskStatsRepo;

    @Value("${trading.max-daily-loss:500}")
    private double maxDailyLoss = 500.0;

    @Value("${trading.max-sector-exposure-pct:25.0}")
    private double maxSectorExposurePct = 25.0;

    @Value("${trading.capital-per-trade:1000}")
    private double capitalPerTrade = 1000.0;

    @Value("${trading.max-positions:5}")
    private int maxPositions = 5;

    @Value("${trading.total-capital:5000}")
    private double totalCapital = 5000.0;

    @Value("${trading.sector-cooldown-minutes:30}")
    private long sectorCooldownMinutes = 30L;

    private final ConcurrentHashMap<String, Instant> sectorStopOutAt = new ConcurrentHashMap<>();

    public boolean isDailyLossLimitHit() {
        return riskStatsRepo.findByTradingDate(LocalDate.now())
            .map(s -> s.getRealizedPnl() != null && s.getRealizedPnl() < -maxDailyLoss)
            .orElse(false);
    }

    /** Returns true when adding another position in `sector` would exceed the 2-per-sector cap
     *  OR when the sector's capital exposure would exceed maxSectorExposurePct of total portfolio. */
    public boolean sectorOverConcentrated(String sector) {
        if (sector == null) return false;
        var openPositions = positionRepository.findByStateIn(
            List.of(PositionState.ENTERING, PositionState.ACTIVE));

        var sectorPositions = openPositions.stream()
            .filter(p -> {
                TickerBeliefState t = tickerRepo.findBySymbol(p.getSymbol()).orElse(null);
                return t != null && sector.equals(t.getSectorName());
            }).toList();

        if (sectorPositions.size() >= 2) return true;

        double totalDeployed = openPositions.stream()
            .mapToDouble(p -> p.getCapitalDeployed() != null ? p.getCapitalDeployed() : 0)
            .sum();
        double sectorDeployed = sectorPositions.stream()
            .mapToDouble(p -> p.getCapitalDeployed() != null ? p.getCapitalDeployed() : 0)
            .sum();

        double totalCapacity = Math.max(totalDeployed, totalCapital);
        if (totalCapacity <= 0) return false;
        double sectorPct = (sectorDeployed / totalCapacity) * 100.0;
        return sectorPct >= maxSectorExposurePct;
    }

    /** Returns sector exposure percentages for monitoring. */
    public Map<String, Double> sectorExposures() {
        var open = positionRepository.findByStateIn(
            List.of(PositionState.ENTERING, PositionState.ACTIVE));
        double totalDeployed = open.stream()
            .mapToDouble(p -> p.getCapitalDeployed() != null ? p.getCapitalDeployed() : 0)
            .sum();
        if (totalDeployed <= 0) return Map.of();
        Map<String, Double> exposures = new HashMap<>();
        for (var p : open) {
            TickerBeliefState t = tickerRepo.findBySymbol(p.getSymbol()).orElse(null);
            String sec = t != null ? t.getSectorName() : "UNKNOWN";
            double cap = p.getCapitalDeployed() != null ? p.getCapitalDeployed() : 0;
            exposures.merge(sec, (cap / totalDeployed) * 100.0, Double::sum);
        }
        return exposures;
    }

    /**
     * Records that {@code sector} had a stop-loss close. Blocks re-entry for sectorCooldownMinutes.
     */
    public void recordSectorStopOut(String sector) {
        if (sector == null) return;
        sectorStopOutAt.put(sector, Instant.now());
        log.warn("[RISK] sector {} stop-out cooldown started ({}min)", sector, sectorCooldownMinutes);
    }

    /**
     * Returns true when sector had a recent stop-out and is still in cooldown.
     */
    public boolean isSectorOnCooldown(String sector) {
        if (sector == null) return false;
        Instant stoppedAt = sectorStopOutAt.get(sector);
        if (stoppedAt == null) return false;
        boolean onCooldown = Duration.between(stoppedAt, Instant.now()).toMinutes() < sectorCooldownMinutes;
        if (onCooldown) {
            long remaining = sectorCooldownMinutes - Duration.between(stoppedAt, Instant.now()).toMinutes();
            log.debug("[RISK] sector {} on cooldown ({}min remaining)", sector, remaining);
        }
        return onCooldown;
    }
}
