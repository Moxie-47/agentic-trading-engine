package com.agentic.trading.beliefs.mutation;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Read-only record of a completed mutation. Mirrors BeliefMutationLog without
 * exposing the JPA entity to callers.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BeliefMutationRecord {
    private Instant at;
    private String type;
    private String key;
    private String field;
    private Double oldValue;
    private Double newValue;
    private Double delta;
    private String source;
    private String reasoning;
}
