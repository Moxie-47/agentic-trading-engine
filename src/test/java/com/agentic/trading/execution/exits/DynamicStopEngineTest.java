package com.agentic.trading.execution.exits;

import com.agentic.trading.execution.entity.Position;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class DynamicStopEngineTest {

    private DynamicStopEngine engine;

    @BeforeEach
    void setUp() {
        engine = new DynamicStopEngine();
    }

    private Position pos(double entry, double stop) {
        return Position.builder()
            .symbol("ABC").direction("LONG").quantity(10)
            .entryPrice(entry).stopLoss(stop).target(entry * 1.05)
            .build();
    }

    @Test
    void update_noOpWhenEntryPriceNull() {
        Position p = Position.builder().symbol("X").direction("LONG")
            .entryPrice(null).stopLoss(95.0).build();
        Position out = engine.update(p, 200.0);
        assertThat(out.getStopLoss()).isEqualTo(95.0);
    }

    @Test
    void update_noOpWhenEntryPriceZero() {
        Position p = Position.builder().symbol("X").direction("LONG")
            .entryPrice(0.0).stopLoss(95.0).build();
        Position out = engine.update(p, 200.0);
        assertThat(out.getStopLoss()).isEqualTo(95.0);
    }

    @Test
    void update_movesStopToBreakeven_at1pctProfit() {
        Position p = pos(100.0, 95.0);
        engine.update(p, 101.0); // +1%
        assertThat(p.getStopLoss()).isEqualTo(100.0);
    }

    @Test
    void update_trailsAt_1_5pctProfit() {
        Position p = pos(100.0, 95.0);
        engine.update(p, 102.0); // +2%, profitPct=2.0 >= 1.5
        // trail = 102 * 0.995 = 101.49 > 95 -> stop moves
        assertThat(p.getStopLoss()).isCloseTo(101.49, org.assertj.core.data.Offset.offset(0.0001));
    }

    @Test
    void update_doesNotMoveStopBelowCurrent() {
        Position p = pos(100.0, 101.6);
        engine.update(p, 102.0);
        // trail 101.49 < existing 101.6 -> stop unchanged
        assertThat(p.getStopLoss()).isEqualTo(101.6);
    }

    @Test
    void update_doesNothingOnFlatPrice() {
        Position p = pos(100.0, 95.0);
        engine.update(p, 100.0);
        assertThat(p.getStopLoss()).isEqualTo(95.0);
    }

    @Test
    void update_short_movesStopToBreakeven_at1pctProfit() {
        Position p = Position.builder()
            .symbol("X").direction("SHORT").quantity(10)
            .entryPrice(100.0).stopLoss(105.0).target(90.0).build();
        engine.update(p, 99.0); // price down 1% = +1% SHORT profit
        assertThat(p.getStopLoss()).isEqualTo(100.0); // moved to breakeven
    }

    @Test
    void update_short_trailsAt_1_5pctProfit() {
        Position p = Position.builder()
            .symbol("X").direction("SHORT").quantity(10)
            .entryPrice(100.0).stopLoss(105.0).target(90.0).build();
        engine.update(p, 98.0); // -2% = +2% SHORT profit
        // trail = 98 * 1.005 = 98.49, which is < 105 -> stop moves down
        assertThat(p.getStopLoss()).isCloseTo(98.49, org.assertj.core.data.Offset.offset(0.0001));
    }

    @Test
    void update_short_doesNotMoveStopAboveCurrent() {
        Position p = Position.builder()
            .symbol("X").direction("SHORT").quantity(10)
            .entryPrice(100.0).stopLoss(98.0).target(90.0).build();
        engine.update(p, 98.0); // trail = 98.49, but existing stop 98.0 < 98.49
        // 98.49 > 98.0 so it would worsen stop, skip
        assertThat(p.getStopLoss()).isEqualTo(98.0);
    }
}
