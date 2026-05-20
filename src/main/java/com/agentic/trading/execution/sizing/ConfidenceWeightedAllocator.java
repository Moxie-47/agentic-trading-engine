package com.agentic.trading.execution.sizing;

import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

/**
 * Allocates a percentage of total capital based on confidence.
 * Formula: capital% = confidence * 50 (rounded to nearest integer).
 * E.g. confidence=0.85 → 42% of 50k = ₹21,250
 *      confidence=0.95 → 47% of 50k = ₹23,750
 */
@Service
public class ConfidenceWeightedAllocator {

    @Value("${trading.total-capital:50000}")
    private double totalCapital;

    public double allocate(TradeHypothesis h) {
        double conf = h.getConfidence() == null ? 0 : h.getConfidence();
        double pct = Math.round(conf * 50);        // confidence * 50, rounded
        double amount = totalCapital * (pct / 100.0);
        return Math.max(1000, Math.min(totalCapital, amount));
    }
}
