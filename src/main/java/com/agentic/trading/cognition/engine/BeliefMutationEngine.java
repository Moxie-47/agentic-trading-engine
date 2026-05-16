package com.agentic.trading.cognition.engine;

import com.agentic.trading.beliefs.service.BeliefMutationService;
import com.agentic.trading.cognition.context.CognitionContext;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Wraps belief mutations as cognition steps that can be composed by higher-
 * level engines (recursive cognition, propagation). Phase 2 provides only
 * a thin pass-through; richer composition arrives with Phase 4 propagation.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BeliefMutationEngine {

    private final BeliefMutationService mutationService;

    public void mutateMarket(double delta, double reliability, String agent, String reason, UUID causation) {
        mutationService.mutateMarketBullish(delta, reliability, agent, reason, causation);
    }

    public void mutateSector(String sector, double delta, double reliability, String agent, String reason, UUID causation) {
        mutationService.mutateSectorMomentum(sector, delta, reliability, agent, reason, causation);
    }

    public void mutateTicker(String symbol, double delta, double reliability, String agent, String reason, UUID causation) {
        mutationService.mutateTickerBullish(symbol, delta, reliability, agent, reason, causation);
    }
}
