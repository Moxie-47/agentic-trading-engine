package com.agentic.trading.hypothesis.reevaluation;

/**
 * Marker interface for reevaluation triggers. Phase 12 may plug in
 * meta-cognition triggers; for now the scheduled reevaluator is the only
 * implementation, kept here for forward compatibility.
 */
public interface ReevaluationTrigger {
    void trigger();
}
