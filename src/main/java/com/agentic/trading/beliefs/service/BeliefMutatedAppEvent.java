package com.agentic.trading.beliefs.service;

public record BeliefMutatedAppEvent(
    String beliefType,
    String beliefKey,
    String fieldMutated,
    double oldValue,
    double newValue,
    String source
) {}
