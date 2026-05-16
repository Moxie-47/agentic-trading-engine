package com.agentic.trading.execution.safety;

import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.execution.lifecycle.PositionState;
import com.agentic.trading.execution.repository.DailyRiskStatsRepository;
import com.agentic.trading.execution.repository.PositionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class RecursiveRiskLimiter {

    private final PositionRepository positionRepository;
    private final TickerBeliefStateRepository tickerRepo;
    private final DailyRiskStatsRepository riskStatsRepo;

    @Value("${trading.max-daily-loss:500}")
    private double maxDailyLoss;

    public boolean isDailyLossLimitHit() {
        return riskStatsRepo.findByTradingDate(LocalDate.now())
            .map(s -> s.getRealizedPnl() != null && s.getRealizedPnl() < -maxDailyLoss)
            .orElse(false);
    }

    /** Returns true when adding another position in `sector` would exceed the 2-per-sector cap. */
    public boolean sectorOverConcentrated(String sector) {
        if (sector == null) return false;
        long count = positionRepository.findByStateIn(
                List.of(PositionState.ENTERING, PositionState.ACTIVE)).stream()
            .filter(p -> {
                TickerBeliefState t = tickerRepo.findBySymbol(p.getSymbol()).orElse(null);
                return t != null && sector.equals(t.getSectorName());
            }).count();
        return count >= 2;
    }
}
