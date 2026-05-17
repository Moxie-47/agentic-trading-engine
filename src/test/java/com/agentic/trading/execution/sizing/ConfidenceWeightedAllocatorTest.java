package com.agentic.trading.execution.sizing;

import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

/** Pure unit tests for ConfidenceWeightedAllocator clamp + formula. */
class ConfidenceWeightedAllocatorTest {

    private ConfidenceWeightedAllocator allocator;

    @BeforeEach
    void setUp() {
        allocator = new ConfidenceWeightedAllocator();
        ReflectionTestUtils.setField(allocator, "baseCapital", 1000.0);
    }

    @Test
    void allocate_floorsAt500_whenConfidenceIsZero() {
        TradeHypothesis h = TradeHypothesis.builder().confidence(0.0).contradictionScore(0.0).build();
        assertThat(allocator.allocate(h)).isEqualTo(500.0);
    }

    @Test
    void allocate_clampsAt2000_whenConfidenceHighAndNoContradiction_butBaseSmall() {
        // baseCapital 1000 * 1.0 * (1-0) = 1000, which is the clamp midpoint — not 2000.
        // To prove the upper clamp, bump baseCapital.
        ReflectionTestUtils.setField(allocator, "baseCapital", 5000.0);
        TradeHypothesis h = TradeHypothesis.builder().confidence(0.9).contradictionScore(0.0).build();
        assertThat(allocator.allocate(h)).isEqualTo(2000.0);
    }

    @Test
    void allocate_returnsRawValue_withinClampWindow() {
        TradeHypothesis h = TradeHypothesis.builder().confidence(0.80).contradictionScore(0.10).build();
        // 1000 * 0.8 * 0.9 = 720
        assertThat(allocator.allocate(h)).isCloseTo(720.0, org.assertj.core.data.Offset.offset(0.0001));
    }

    @Test
    void allocate_handlesNullConfidenceAsZero() {
        TradeHypothesis h = TradeHypothesis.builder().confidence(null).contradictionScore(0.10).build();
        assertThat(allocator.allocate(h)).isEqualTo(500.0);
    }

    @Test
    void allocate_handlesNullContradictionAsZero() {
        TradeHypothesis h = TradeHypothesis.builder().confidence(0.80).contradictionScore(null).build();
        assertThat(allocator.allocate(h)).isCloseTo(800.0, org.assertj.core.data.Offset.offset(0.0001));
    }
}
