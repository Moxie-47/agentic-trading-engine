package com.agentic.trading.propagation.engine;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PropagationResult {
    private int beliefsAffected;
    private int depthReached;
    private long durationMs;
}
