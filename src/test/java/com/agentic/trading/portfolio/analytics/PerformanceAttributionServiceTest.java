package com.agentic.trading.portfolio.analytics;

import com.agentic.trading.execution.entity.Position;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class PerformanceAttributionServiceTest {

    private final PerformanceAttributionService svc = new PerformanceAttributionService();

    @Test
    void forPosition_copiesFieldsToAttribution() {
        Position p = Position.builder()
            .symbol("ABC").direction("LONG").quantity(10)
            .entryPrice(100.0).stopLoss(95.0).target(105.0).capitalDeployed(1000.0)
            .entryReason("AGENT-X bullish")
            .exitReason("Target reached")
            .realizedPnl(123.45)
            .build();
        PerformanceAttributionService.Attribution a = svc.forPosition(p);
        assertThat(a.getSymbol()).isEqualTo("ABC");
        assertThat(a.getEntryAgentReason()).isEqualTo("AGENT-X bullish");
        assertThat(a.getExitReason()).isEqualTo("Target reached");
        assertThat(a.getRealizedPnl()).isEqualTo(123.45);
    }

    @Test
    void forPosition_passesNullsThrough() {
        Position p = Position.builder()
            .symbol("X").direction("LONG").quantity(1)
            .entryPrice(100.0).stopLoss(95.0).target(105.0).capitalDeployed(100.0)
            .build();
        PerformanceAttributionService.Attribution a = svc.forPosition(p);
        assertThat(a.getSymbol()).isEqualTo("X");
        assertThat(a.getRealizedPnl()).isNull();
        assertThat(a.getEntryAgentReason()).isNull();
        assertThat(a.getExitReason()).isNull();
    }
}
