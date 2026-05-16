package com.agentic.trading.cognition.engine;

import com.agentic.trading.beliefs.service.BeliefStateService;
import com.agentic.trading.cognition.context.CognitionContext;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Snapshots the current belief state for a decision step. Phase 4
 * propagation and Phase 6 agents both ask the engine for a fresh context
 * before each evaluation cycle.
 */
@Service
@RequiredArgsConstructor
public class RecursiveCognitionEngine {

    private final BeliefStateService stateService;

    public CognitionContext snapshot() {
        return CognitionContext.builder()
            .market(stateService.market())
            .sectors(stateService.sectors())
            .tickers(stateService.allTickers())
            .correlationId(UUID.randomUUID())
            .build();
    }
}
