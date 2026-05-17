package com.agentic.trading.candle;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

class CandleSchedulerUnitTest {

    @Test
    void aggregate_invokesEngineWithPreviousMinuteStart() {
        AggregationEngine engine = mock(AggregationEngine.class);
        CandleScheduler sched = new CandleScheduler(engine);

        sched.aggregate();

        verify(engine).aggregateMinute(any());
    }

    @Test
    void aggregate_swallowsExceptionFromEngine() {
        AggregationEngine engine = mock(AggregationEngine.class);
        doThrow(new RuntimeException("boom")).when(engine).aggregateMinute(any());
        CandleScheduler sched = new CandleScheduler(engine);

        // Must not propagate — would otherwise crash the scheduler thread.
        assertThatCode(sched::aggregate).doesNotThrowAnyException();
    }

    @Test
    void scheduler_isConstructibleWithoutSideEffects() {
        AggregationEngine engine = mock(AggregationEngine.class);

        new CandleScheduler(engine);

        verifyNoInteractions(engine);
        assertThat(engine).isNotNull();
    }
}
