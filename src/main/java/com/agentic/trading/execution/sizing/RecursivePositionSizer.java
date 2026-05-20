package com.agentic.trading.execution.sizing;

import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Picks an integer share count given allocated capital and entry price.
 * Guarantees at least 1 share when the allocator's max ceiling can cover
 * the entry price, so high-priced symbols (e.g. INFY at ~1850) still trade.
 */
@Service
@RequiredArgsConstructor
public class RecursivePositionSizer {

    private final ConfidenceWeightedAllocator allocator;

    @Value("${trading.position-sizer.max-stretch:5000}")
    private double maxStretch;

    public int sharesFor(TradeHypothesis h, double entryPrice) {
        if (entryPrice <= 0) return 0;
        double capital = allocator.allocate(h);
        int shares = (int) Math.floor(capital / entryPrice);
        if (shares == 0 && entryPrice <= maxStretch) {
            return 1;
        }
        return shares;
    }
}
