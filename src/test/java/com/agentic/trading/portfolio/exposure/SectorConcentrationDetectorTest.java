package com.agentic.trading.portfolio.exposure;

import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.execution.entity.Position;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class SectorConcentrationDetectorTest {

    private TickerBeliefStateRepository tickerRepo;
    private SectorConcentrationDetector detector;

    @BeforeEach
    void setUp() {
        tickerRepo = Mockito.mock(TickerBeliefStateRepository.class);
        detector = new SectorConcentrationDetector(tickerRepo);
    }

    private Position pos(String sym, double capital) {
        return Position.builder().symbol(sym).direction("LONG").quantity(1)
            .entryPrice(100.0).stopLoss(95.0).target(105.0)
            .capitalDeployed(capital).build();
    }

    private void stubSector(String sym, String sector) {
        TickerBeliefState t = new TickerBeliefState();
        t.setSymbol(sym); t.setSectorName(sector);
        Mockito.when(tickerRepo.findBySymbol(sym)).thenReturn(Optional.of(t));
    }

    @Test
    void exposure_emptyMapForEmptyInput() {
        assertThat(detector.exposure(List.of())).isEmpty();
    }

    @Test
    void exposure_sumsCapitalBySector() {
        stubSector("A", "IT"); stubSector("B", "IT"); stubSector("C", "BANKING");
        Map<String, Double> out = detector.exposure(List.of(pos("A", 500.0), pos("B", 300.0), pos("C", 200.0)));
        assertThat(out).containsEntry("IT", 800.0).containsEntry("BANKING", 200.0);
    }

    @Test
    void exposure_bucketsToUnknownWhenNoBelief() {
        Mockito.when(tickerRepo.findBySymbol("Z")).thenReturn(Optional.empty());
        Map<String, Double> out = detector.exposure(List.of(pos("Z", 100.0)));
        assertThat(out).containsEntry("UNKNOWN", 100.0);
    }

    @Test
    void exposure_bucketsToUnknownWhenBeliefHasNullSector() {
        TickerBeliefState t = new TickerBeliefState();
        t.setSymbol("Z");
        Mockito.when(tickerRepo.findBySymbol("Z")).thenReturn(Optional.of(t));
        Map<String, Double> out = detector.exposure(List.of(pos("Z", 100.0)));
        assertThat(out).containsEntry("UNKNOWN", 100.0);
    }

    @Test
    void percentExposure_emptyMapForEmptyInput() {
        assertThat(detector.percentExposure(Map.of())).isEmpty();
    }

    @Test
    void percentExposure_emptyMapForAllZero() {
        assertThat(detector.percentExposure(Map.of("IT", 0.0, "BANKING", 0.0))).isEmpty();
    }

    @Test
    void percentExposure_dividesByTotal() {
        Map<String, Double> out = detector.percentExposure(Map.of("IT", 800.0, "BANKING", 200.0));
        assertThat(out).containsEntry("IT", 0.8).containsEntry("BANKING", 0.2);
    }
}
