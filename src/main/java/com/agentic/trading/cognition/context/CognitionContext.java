package com.agentic.trading.cognition.context;

import com.agentic.trading.beliefs.entity.MarketBeliefState;
import com.agentic.trading.beliefs.entity.SectorBeliefState;
import com.agentic.trading.beliefs.entity.TickerBeliefState;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

/**
 * Read-only snapshot of beliefs surrounding a particular decision point.
 * Used by agents and the hypothesis generator to evaluate state without
 * holding repository references.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CognitionContext {
    private MarketBeliefState market;
    private List<SectorBeliefState> sectors;
    private List<TickerBeliefState> tickers;
    private UUID correlationId;
}
