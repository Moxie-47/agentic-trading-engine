package com.agentic.trading.execution.sizing;

import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Allocates capital = base * confidence * (1 - contradiction), clamped to
 * [500, 2000].
 */
@Service
public class ConfidenceWeightedAllocator {

    @Value("${trading.capital-per-trade:1000}")
    private double baseCapital;

    public double allocate(TradeHypothesis h) {
        double conf = h.getConfidence() == null ? 0 : h.getConfidence();
        double contra = h.getContradictionScore() == null ? 0 : h.getContradictionScore();
        double raw = baseCapital * conf * (1 - contra);
        return Math.max(500, Math.min(2000, raw));
    }
}
