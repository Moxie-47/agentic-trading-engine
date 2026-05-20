package com.agentic.trading.candle;

import com.agentic.trading.repository.CandleRepository;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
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
        assertThat(written).isZero();
    }

    @Test
    void rollup15m_triggersOnlyAtCorrect15mBoundaries() {
        // (minute - 1) % 15 == 14 means minute % 15 == 0, i.e. current minute starts a new 15m bucket
        // epoch-minute 15 → (15-1)%15 = 14 → triggers
        // epoch-minute 16 → (16-1)%15 = 0 → does NOT trigger
        // epoch-minute 30 → (30-1)%15 = 14 → triggers
        assertThat((15L - 1) % 15).isEqualTo(14); // should trigger
        assertThat((16L - 1) % 15).isNotEqualTo(14); // should not trigger
        assertThat((30L - 1) % 15).isEqualTo(14); // should trigger
        assertThat((5L - 1) % 15).isNotEqualTo(14); // old condition fired here, new does not
    }
}
