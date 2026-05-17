package com.agentic.trading.candle;

import com.agentic.trading.repository.CandleRepository;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static java.util.Collections.emptyList;

/**
 * Pure unit coverage of MultiIntervalAggregator.aggregate() — the scheduled
 * @Scheduled trampoline that invokes rollUp(5) and, on every 5-minute
 * boundary, rollUp(15). Verifies the catch-all swallows exceptions.
 */
class MultiIntervalAggregatorUnitTest {

    @Test
    void aggregate_swallowsExceptionsFromRollUp() {
        CandleRepository repo = mock(CandleRepository.class);
        doThrow(new RuntimeException("boom")).when(repo)
            .findDistinctSymbolsByIntervalAndTimestampBetween(anyString(), any(), any());
        MultiIntervalAggregator agg = new MultiIntervalAggregator(repo);

        assertThatCode(agg::aggregate).doesNotThrowAnyException();
    }

    @Test
    void rollUp_returnsZeroForEmptyBucket() {
        CandleRepository repo = mock(CandleRepository.class);
        when(repo.findDistinctSymbolsByIntervalAndTimestampBetween(anyString(), any(), any()))
            .thenReturn(emptyList());
        MultiIntervalAggregator agg = new MultiIntervalAggregator(repo);

        int written = agg.rollUp(5);

        // No symbols, no work, no writes.
        org.assertj.core.api.Assertions.assertThat(written).isZero();
    }
}
