package com.agentic.trading.beliefs.mutation;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * In-flight description of a mutation request. Used by callers that build
 * mutations programmatically before submitting them to BeliefMutationService.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BeliefMutation {
    private BeliefMutationType type;
    private String key;          // sector name, ticker symbol, or "MARKET"
    private String field;
    private double delta;
    private double reliabilityScore;
    private String source;
    private String reasoning;
    private UUID causationId;
}
