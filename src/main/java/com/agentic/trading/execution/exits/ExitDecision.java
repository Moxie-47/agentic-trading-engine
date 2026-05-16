package com.agentic.trading.execution.exits;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExitDecision {
    private boolean shouldExit;
    private String reason;

    public static ExitDecision exit(String reason) { return new ExitDecision(true, reason); }
    public static ExitDecision hold() { return new ExitDecision(false, null); }
}
