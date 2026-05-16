package com.agentic.trading.cognition.inference;

import com.agentic.trading.beliefs.entity.MarketBeliefState;
import com.agentic.trading.beliefs.entity.TickerBeliefState;
import org.springframework.stereotype.Service;

/**
 * Rule-based inference helpers shared by agents.
 * Phase 14 may layer LLM-based inference on top of this.
 */
@Service
public class BasicInferenceEngine {

    public String inferDirection(TickerBeliefState t) {
        if (t == null) return "UNKNOWN";
        double bull = t.getBullishConfidence();
        double bear = t.getBearishConfidence();
        if (bull > 0.65 && bear < 0.45) return "LONG";
        if (bear > 0.65 && bull < 0.45) return "SHORT";
        return "NEUTRAL";
    }

    public boolean isHighlyUncertain(TickerBeliefState t) {
        if (t == null) return true;
        double spread = Math.abs(t.getBullishConfidence() - t.getBearishConfidence());
        return spread < 0.15;
    }

    public boolean inPanicRegime(MarketBeliefState m) {
        return m != null && "PANIC".equals(m.getActiveRegime());
    }
}
