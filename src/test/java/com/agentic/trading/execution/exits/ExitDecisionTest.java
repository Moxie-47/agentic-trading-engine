package com.agentic.trading.execution.exits;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ExitDecisionTest {

    @Test
    void exit_marksShouldExitTrue_andStoresReason() {
        ExitDecision d = ExitDecision.exit("stop hit");
        assertThat(d.isShouldExit()).isTrue();
        assertThat(d.getReason()).isEqualTo("stop hit");
    }

    @Test
    void hold_marksShouldExitFalse_andLeavesReasonNull() {
        ExitDecision d = ExitDecision.hold();
        assertThat(d.isShouldExit()).isFalse();
        assertThat(d.getReason()).isNull();
    }
}
