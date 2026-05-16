package com.agentic.trading.portfolio.analytics;

import com.agentic.trading.execution.entity.Position;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Phase 12 will use this to score per-agent / per-signal contribution to
 * realized P&L.
 */
@Service
public class PerformanceAttributionService {

    public Attribution forPosition(Position p) {
        return Attribution.builder()
            .symbol(p.getSymbol())
            .entryAgentReason(p.getEntryReason())
            .exitReason(p.getExitReason())
            .realizedPnl(p.getRealizedPnl())
            .build();
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Attribution {
        private String symbol;
        private String entryAgentReason;
        private String exitReason;
        private Double realizedPnl;
    }
}
