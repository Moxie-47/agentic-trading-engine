package com.agentic.trading.portfolio.exposure;

import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.execution.entity.Position;
import com.agentic.trading.execution.lifecycle.PositionState;
import com.agentic.trading.execution.repository.PositionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ExposureBalancerTest {

    private PositionRepository positionRepo;
    private TickerBeliefStateRepository tickerRepo;
    private SectorConcentrationDetector detector;
    private ExposureBalancer balancer;

    @BeforeEach
    void setUp() {
        positionRepo = Mockito.mock(PositionRepository.class);
        tickerRepo = Mockito.mock(TickerBeliefStateRepository.class);
        detector = new SectorConcentrationDetector(tickerRepo);
        balancer = new ExposureBalancer(positionRepo, detector);
    }

    private Position p(String sym, double cap) {
        return Position.builder().symbol(sym).direction("LONG").quantity(1)
            .entryPrice(100.0).stopLoss(95.0).target(105.0)
            .capitalDeployed(cap).build();
    }

    private void stub(String sym, String sector) {
        TickerBeliefState t = new TickerBeliefState();
        t.setSymbol(sym); t.setSectorName(sector);
        when(tickerRepo.findBySymbol(sym)).thenReturn(Optional.of(t));
    }

    @Test
    void warnIfOverweight_returnsEarlyOnEmpty() {
        when(positionRepo.findByStateIn(any())).thenReturn(List.of());
        balancer.warnIfOverweight();
        // no positions => no further interaction with tickerRepo
        verify(tickerRepo, never()).findBySymbol(any());
    }

    @Test
    void warnIfOverweight_noWarningBelow60pct() {
        stub("A", "IT"); stub("B", "BANKING");
        when(positionRepo.findByStateIn(List.of(PositionState.ENTERING, PositionState.ACTIVE)))
            .thenReturn(List.of(p("A", 500.0), p("B", 500.0)));
        balancer.warnIfOverweight();
        // detector was called for each symbol exactly once
        verify(tickerRepo, times(1)).findBySymbol("A");
        verify(tickerRepo, times(1)).findBySymbol("B");
    }

    @Test
    void warnIfOverweight_doesNotThrow_aboveThreshold() {
        stub("A", "IT"); stub("B", "IT"); stub("C", "BANKING");
        when(positionRepo.findByStateIn(any()))
            .thenReturn(List.of(p("A", 900.0), p("B", 900.0), p("C", 100.0)));
        // 1800 / 1900 = ~95% in IT — fires log.warn but no throw
        balancer.warnIfOverweight();
    }
}
