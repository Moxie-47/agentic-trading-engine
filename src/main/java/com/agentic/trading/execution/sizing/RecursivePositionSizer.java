package com.agentic.trading.execution.sizing;

import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Picks an integer share count given allocated capital and entry price.
 * Phase-2+ may extend with lot-size handling for derivatives.
 */
@Service
@RequiredArgsConstructor
public class RecursivePositionSizer {

    private final ConfidenceWeightedAllocator allocator;

    public int sharesFor(TradeHypothesis h, double entryPrice) {
        if (entryPrice <= 0) return 0;
        double capital = allocator.allocate(h);
        return (int) Math.floor(capital / entryPrice);
    }
}
