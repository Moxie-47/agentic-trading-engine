package com.agentic.trading.execution.safety;

import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.execution.entity.DailyRiskStats;
import com.agentic.trading.execution.entity.Position;
import com.agentic.trading.execution.lifecycle.PositionState;
import com.agentic.trading.execution.repository.DailyRiskStatsRepository;
import com.agentic.trading.execution.repository.PositionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class RecursiveRiskLimiterTest {

    private PositionRepository positionRepo;
    private TickerBeliefStateRepository tickerRepo;
    private DailyRiskStatsRepository riskRepo;
    private RecursiveRiskLimiter limiter;

    @BeforeEach
    void setUp() {
        positionRepo = Mockito.mock(PositionRepository.class);
        tickerRepo = Mockito.mock(TickerBeliefStateRepository.class);
        riskRepo = Mockito.mock(DailyRiskStatsRepository.class);
        limiter = new RecursiveRiskLimiter(positionRepo, tickerRepo, riskRepo);
        ReflectionTestUtils.setField(limiter, "maxDailyLoss", 500.0);
    }

    @Test
    void dailyLossLimit_falseWhenNoStats() {
        when(riskRepo.findByTradingDate(any())).thenReturn(Optional.empty());
        assertThat(limiter.isDailyLossLimitHit()).isFalse();
    }

    @Test
    void dailyLossLimit_falseAboveThreshold() {
        DailyRiskStats s = DailyRiskStats.builder()
            .tradingDate(LocalDate.now()).realizedPnl(-499.0).build();
        when(riskRepo.findByTradingDate(any())).thenReturn(Optional.of(s));
        assertThat(limiter.isDailyLossLimitHit()).isFalse();
    }

    @Test
    void dailyLossLimit_trueBeyondThreshold() {
        DailyRiskStats s = DailyRiskStats.builder()
            .tradingDate(LocalDate.now()).realizedPnl(-501.0).build();
        when(riskRepo.findByTradingDate(any())).thenReturn(Optional.of(s));
        assertThat(limiter.isDailyLossLimitHit()).isTrue();
    }

    @Test
    void sectorOverConcentrated_falseForNullSector() {
        assertThat(limiter.sectorOverConcentrated(null)).isFalse();
    }

    @Test
    void sectorOverConcentrated_falseBelowCap() {
        Position p = Position.builder().symbol("A").direction("LONG").quantity(1)
            .entryPrice(100.0).stopLoss(95.0).target(105.0).capitalDeployed(100.0).build();
        when(positionRepo.findByStateIn(List.of(PositionState.ENTERING, PositionState.ACTIVE)))
            .thenReturn(List.of(p));
        TickerBeliefState t = new TickerBeliefState();
        t.setSymbol("A"); t.setSectorName("IT");
        when(tickerRepo.findBySymbol("A")).thenReturn(Optional.of(t));
        assertThat(limiter.sectorOverConcentrated("IT")).isFalse();
    }

    @Test
    void sectorOverConcentrated_trueWhenTwoPositionsInSector() {
        Position p1 = Position.builder().symbol("A").direction("LONG").quantity(1)
            .entryPrice(100.0).stopLoss(95.0).target(105.0).capitalDeployed(100.0).build();
        Position p2 = Position.builder().symbol("B").direction("LONG").quantity(1)
            .entryPrice(100.0).stopLoss(95.0).target(105.0).capitalDeployed(100.0).build();
        when(positionRepo.findByStateIn(List.of(PositionState.ENTERING, PositionState.ACTIVE)))
            .thenReturn(List.of(p1, p2));
        TickerBeliefState tA = new TickerBeliefState();
        tA.setSymbol("A"); tA.setSectorName("IT");
        TickerBeliefState tB = new TickerBeliefState();
        tB.setSymbol("B"); tB.setSectorName("IT");
        when(tickerRepo.findBySymbol("A")).thenReturn(Optional.of(tA));
        when(tickerRepo.findBySymbol("B")).thenReturn(Optional.of(tB));
        assertThat(limiter.sectorOverConcentrated("IT")).isTrue();
    }
}
