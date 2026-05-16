package com.agentic.trading.agents.core;

import com.agentic.trading.eventsourcing.entity.CognitiveEvent;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;

import java.util.Set;

public interface CognitiveAgent {

    String agentId();

    String displayName();

    void onEvent(CognitiveEvent event);

    void evaluate();

    AgentHealth health();

    double reliabilityScore();

    Set<CognitiveEventType> subscribedEventTypes();
}
