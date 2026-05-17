package com.agentic.trading.execution.exits;

import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.execution.entity.Position;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class ContradictionExitEngineTest {

    private TickerBeliefStateRepository tickerRepo;
    private ContradictionExitEngine engine;

    @BeforeEach
    void setUp() {
        tickerRepo = Mockito.mock(TickerBeliefStateRepository.class);
        engine = new ContradictionExitEngine(tickerRepo);
    }

    private Position p(String sym) {
        return Position.builder().symbol(sym).direction("LONG").quantity(1)
            .entryPrice(100.0).stopLoss(95.0).target(105.0).build();
    }

    @Test
    void shouldExit_falseWhenNoBeliefState() {
        Mockito.when(tickerRepo.findBySymbol("ABC")).thenReturn(Optional.empty());
        assertThat(engine.shouldExitDueToContradiction(p("ABC"))).isFalse();
    }

    @Test
    void shouldExit_falseWhenContradictionNull() {
        TickerBeliefState t = new TickerBeliefState();
        t.setContradictionScore(null);
        Mockito.when(tickerRepo.findBySymbol("ABC")).thenReturn(Optional.of(t));
        assertThat(engine.shouldExitDueToContradiction(p("ABC"))).isFalse();
    }

    @Test
    void shouldExit_falseBelowThreshold() {
        TickerBeliefState t = new TickerBeliefState();
        t.setContradictionScore(0.49);
        Mockito.when(tickerRepo.findBySymbol("ABC")).thenReturn(Optional.of(t));
        assertThat(engine.shouldExitDueToContradiction(p("ABC"))).isFalse();
    }

    @Test
    void shouldExit_trueAboveThreshold() {
        TickerBeliefState t = new TickerBeliefState();
        t.setContradictionScore(0.51);
        Mockito.when(tickerRepo.findBySymbol("ABC")).thenReturn(Optional.of(t));
        assertThat(engine.shouldExitDueToContradiction(p("ABC"))).isTrue();
    }
}
