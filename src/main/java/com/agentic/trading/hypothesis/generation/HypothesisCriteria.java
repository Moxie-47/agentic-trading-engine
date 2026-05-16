package com.agentic.trading.hypothesis.generation;

/** Mutable criteria bundle (Phase 12 may tune via meta-cognition). */
public record HypothesisCriteria(
    double minTickerConfidence,
    double minSectorConfidence,
    double maxContradiction
) {
    public static HypothesisCriteria defaults() {
        return new HypothesisCriteria(0.72, 0.60, 0.30);
    }
}
