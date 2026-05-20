package com.agentic.trading.execution.exits;

import com.agentic.trading.beliefs.entity.MarketBeliefState;
import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.MarketBeliefStateRepository;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.execution.entity.Position;
import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import com.agentic.trading.hypothesis.lifecycle.HypothesisState;
import com.agentic.trading.hypothesis.repository.TradeHypothesisRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;

/** Unit tests for the 8 exit checks. Market/ticker repos mocked. */
class RecursiveExitEngineTest {

    private TradeHypothesisRepository hypRepo;
    private TickerBeliefStateRepository tickerRepo;
    private MarketBeliefStateRepository marketRepo;
    private RecursiveExitEngine engine;

    @BeforeEach
    void setUp() {
        hypRepo = Mockito.mock(TradeHypothesisRepository.class);
        tickerRepo = Mockito.mock(TickerBeliefStateRepository.class);
        marketRepo = Mockito.mock(MarketBeliefStateRepository.class);
        engine = new RecursiveExitEngine(hypRepo, tickerRepo, marketRepo);

        // Default to neutral state. Mock findSingleton directly because default
        // interface methods aren't invoked on mockito mocks.
        MarketBeliefState neutral = new MarketBeliefState();
        neutral.setActiveRegime("NEUTRAL");
        Mockito.when(marketRepo.findSingleton()).thenReturn(neutral);
        Mockito.when(tickerRepo.findBySymbol(anyString())).thenReturn(Optional.empty());
    }

    private Position longAt(double entry, double stop, double target) {
        return Position.builder().symbol("ABC").direction("LONG").quantity(10)
            .entryPrice(entry).stopLoss(stop).target(target)
            .hypothesisId(UUID.randomUUID()).build();
    }

    @Test
    void evaluate_hardStop_firesWhenPriceAtOrBelowStop() {
        Position p = longAt(100, 95, 105);
        ExitDecision d = engine.evaluate(p, 94.99);
        assertThat(d.isShouldExit()).isTrue();
        assertThat(d.getReason()).contains("Hard stop loss");
    }

    @Test
    void evaluate_target_firesWhenPriceAtOrAboveTarget() {
        Position p = longAt(100, 95, 105);
        ExitDecision d = engine.evaluate(p, 105.0);
        assertThat(d.isShouldExit()).isTrue();
        assertThat(d.getReason()).contains("Target reached");
    }

    @Test
    void evaluate_hypothesisInvalidated_fires() {
        Position p = longAt(100, 95, 105);
        TradeHypothesis h = TradeHypothesis.builder()
            .id(p.getHypothesisId()).state(HypothesisState.INVALIDATED)
            .invalidationReason("contradicted").confidence(0.5)
            .symbol("ABC").direction("LONG").build();
        Mockito.when(hypRepo.findById(p.getHypothesisId())).thenReturn(Optional.of(h));
        ExitDecision d = engine.evaluate(p, 100.0);
        assertThat(d.isShouldExit()).isTrue();
        assertThat(d.getReason()).contains("invalidated");
    }

    @Test
    void evaluate_contradictionSpike_fires() {
        Position p = longAt(100, 95, 105);
        TickerBeliefState t = new TickerBeliefState();
        t.setContradictionScore(0.6);
        Mockito.when(tickerRepo.findBySymbol("ABC")).thenReturn(Optional.of(t));
        ExitDecision d = engine.evaluate(p, 100.0);
        assertThat(d.isShouldExit()).isTrue();
        assertThat(d.getReason()).contains("Contradiction spike");
    }

    @Test
    void evaluate_bullishCollapse_fires_forLong() {
        Position p = longAt(100, 95, 105);
        TickerBeliefState t = new TickerBeliefState();
        t.setContradictionScore(0.0);
        t.setBullishConfidence(0.30);
        Mockito.when(tickerRepo.findBySymbol("ABC")).thenReturn(Optional.of(t));
        ExitDecision d = engine.evaluate(p, 100.0);
        assertThat(d.isShouldExit()).isTrue();
        assertThat(d.getReason()).contains("Bullish collapsed");
    }

    @Test
    void evaluate_marketPanic_fires() {
        Position p = longAt(100, 95, 105);
        MarketBeliefState panic = new MarketBeliefState();
        panic.setActiveRegime("PANIC");
        Mockito.when(marketRepo.findSingleton()).thenReturn(panic);
        ExitDecision d = engine.evaluate(p, 100.0);
        assertThat(d.isShouldExit()).isTrue();
        assertThat(d.getReason()).contains("PANIC");
    }

    @Test
    void evaluate_returnsHold_whenAllChecksPass_priceWithinSafeBand() {
        Position p = longAt(100, 95, 105);
        ExitDecision d = engine.evaluate(p, 100.1);
        // time-of-day check may force exit after 15:20 IST. The test asserts the
        // *type* of decision: either hold OR time-based exit. Either way, none of
        // the higher-priority blocks fired.
        if (d.isShouldExit()) {
            assertThat(d.getReason()).containsAnyOf("Time-based", "HIGH_VOLATILITY");
        } else {
            assertThat(d.getReason()).isNull();
        }
    }

    private Position shortAt(double entry, double stop, double target) {
        return Position.builder().symbol("ABC").direction("SHORT").quantity(10)
            .entryPrice(entry).stopLoss(stop).target(target)
            .hypothesisId(UUID.randomUUID()).build();
    }

    @Test
    void evaluate_hardStop_firesForShort_whenPriceRisesAboveStop() {
        Position p = shortAt(100, 105, 95);
        ExitDecision d = engine.evaluate(p, 105.01);
        assertThat(d.isShouldExit()).isTrue();
        assertThat(d.getReason()).contains("Hard stop loss (SHORT)");
    }

    @Test
    void evaluate_target_firesForShort_whenPriceDropsBelowTarget() {
        Position p = shortAt(100, 105, 95);
        ExitDecision d = engine.evaluate(p, 94.99);
        assertThat(d.isShouldExit()).isTrue();
        assertThat(d.getReason()).contains("Target reached (SHORT)");
    }

    @Test
    void evaluate_bearishCollapse_firesForShort() {
        Position p = shortAt(100, 105, 95);
        TickerBeliefState t = new TickerBeliefState();
        t.setContradictionScore(0.0);
        t.setBearishConfidence(0.30);
        Mockito.when(tickerRepo.findBySymbol("ABC")).thenReturn(Optional.of(t));
        ExitDecision d = engine.evaluate(p, 100.0);
        assertThat(d.isShouldExit()).isTrue();
        assertThat(d.getReason()).contains("Bearish collapsed");
    }

    @Test
    void evaluate_highVolatilityRegime_firesExit() {
        Position p = longAt(100, 95, 105);
        MarketBeliefState hv = new MarketBeliefState();
        hv.setActiveRegime("HIGH_VOLATILITY");
        Mockito.when(marketRepo.findSingleton()).thenReturn(hv);
        ExitDecision d = engine.evaluate(p, 100.0);
        assertThat(d.isShouldExit()).isTrue();
        assertThat(d.getReason()).contains("HIGH_VOLATILITY");
    }
}
