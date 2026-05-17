package com.agentic.trading.execution.sizing;

import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

class RecursivePositionSizerTest {

    private ConfidenceWeightedAllocator allocator;
    private RecursivePositionSizer sizer;

    @BeforeEach
    void setUp() {
        allocator = Mockito.mock(ConfidenceWeightedAllocator.class);
        sizer = new RecursivePositionSizer(allocator);
        ReflectionTestUtils.setField(sizer, "maxStretch", 2000.0);
    }

    @Test
    void sharesFor_returnsZero_whenEntryPriceNonPositive() {
        TradeHypothesis h = TradeHypothesis.builder().confidence(0.8).contradictionScore(0.1).build();
        assertThat(sizer.sharesFor(h, 0.0)).isZero();
        assertThat(sizer.sharesFor(h, -10.0)).isZero();
    }

    @Test
    void sharesFor_floorsDivision() {
        TradeHypothesis h = TradeHypothesis.builder().confidence(0.8).contradictionScore(0.1).build();
        when(allocator.allocate(any())).thenReturn(1000.0);
        // 1000 / 333.33 = 3 (floor)
        assertThat(sizer.sharesFor(h, 333.33)).isEqualTo(3);
    }

    @Test
    void sharesFor_returnsOne_whenAllocationLessThanPrice_butPriceUnderStretch() {
        TradeHypothesis h = TradeHypothesis.builder().confidence(0.8).contradictionScore(0.1).build();
        when(allocator.allocate(any())).thenReturn(500.0);
        assertThat(sizer.sharesFor(h, 1800.0)).isEqualTo(1);
    }

    @Test
    void sharesFor_returnsZero_whenPriceExceedsMaxStretch() {
        TradeHypothesis h = TradeHypothesis.builder().confidence(0.8).contradictionScore(0.1).build();
        when(allocator.allocate(any())).thenReturn(500.0);
        assertThat(sizer.sharesFor(h, 5000.0)).isZero();
    }

    @Test
    void sharesFor_returnsManyShares_whenAllocationFarExceedsPrice() {
        TradeHypothesis h = TradeHypothesis.builder().confidence(0.8).contradictionScore(0.1).build();
        when(allocator.allocate(any())).thenReturn(2000.0);
        assertThat(sizer.sharesFor(h, 10.0)).isEqualTo(200);
    }
}
