package com.agentic.trading.replay.reconstruction;

import com.agentic.trading.beliefs.entity.BeliefMutationLog;
import com.agentic.trading.beliefs.repository.BeliefMutationLogRepository;
import com.agentic.trading.replay.dto.ReplayBeliefState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;

class BeliefStateReconstructorTest {

    private BeliefMutationLogRepository repo;
    private BeliefStateReconstructor reconstructor;

    @BeforeEach
    void setUp() {
        repo = Mockito.mock(BeliefMutationLogRepository.class);
        reconstructor = new BeliefStateReconstructor(repo);
    }

    private BeliefMutationLog mut(String type, String key, double delta) {
        return BeliefMutationLog.builder()
            .id(UUID.randomUUID()).createdAt(Instant.now())
            .beliefType(type).beliefKey(key).fieldMutated("bullish_confidence")
            .mutationDelta(delta).oldValue(0.5).newValue(0.5 + delta)
            .mutationSource("test").build();
    }

    @Test
    void reconstruct_emptyMutations_yieldsBaselineState() {
        Mockito.when(repo.findByCreatedAtBetween(any(), any())).thenReturn(List.of());
        ReplayBeliefState s = reconstructor.reconstruct(LocalDate.now(), Instant.now());
        assertThat(s.getMarketBullish()).isEqualTo(0.5);
        assertThat(s.getTickerBullish()).isEmpty();
        assertThat(s.getSectorMomentum()).isEmpty();
        assertThat(s.getMutationsApplied()).isZero();
    }

    @Test
    void reconstruct_sumsDeltasByTickerAndSector() {
        Mockito.when(repo.findByCreatedAtBetween(any(), any())).thenReturn(List.of(
            mut("TICKER", "RELIANCE", 0.1),
            mut("TICKER", "RELIANCE", 0.05),
            mut("TICKER", "INFY", -0.2),
            mut("SECTOR", "IT", 0.15)
        ));
        ReplayBeliefState s = reconstructor.reconstruct(LocalDate.now(), Instant.now());
        // base 0.5 + sum delta then clamp[0.05, 0.99]
        assertThat(s.getTickerBullish().get("RELIANCE")).isEqualTo(0.65);
        assertThat(s.getTickerBullish().get("INFY")).isCloseTo(0.30, org.assertj.core.data.Offset.offset(1e-6));
        assertThat(s.getSectorMomentum().get("IT")).isEqualTo(0.65);
        assertThat(s.getMutationsApplied()).isEqualTo(4);
    }

    @Test
    void reconstruct_marketMutations_directlyAdjustMarketBullish() {
        Mockito.when(repo.findByCreatedAtBetween(any(), any())).thenReturn(List.of(
            mut("MARKET", "MARKET", 0.2),
            mut("MARKET", "MARKET", -0.1)
        ));
        ReplayBeliefState s = reconstructor.reconstruct(LocalDate.now(), Instant.now());
        assertThat(s.getMarketBullish()).isCloseTo(0.6, org.assertj.core.data.Offset.offset(1e-6));
    }

    @Test
    void reconstruct_clampsAt0_05() {
        Mockito.when(repo.findByCreatedAtBetween(any(), any())).thenReturn(List.of(
            mut("TICKER", "BAD", -1.0)));
        ReplayBeliefState s = reconstructor.reconstruct(LocalDate.now(), Instant.now());
        assertThat(s.getTickerBullish().get("BAD")).isEqualTo(0.05);
    }

    @Test
    void reconstruct_clampsAt0_99() {
        Mockito.when(repo.findByCreatedAtBetween(any(), any())).thenReturn(List.of(
            mut("TICKER", "GOOD", 5.0)));
        ReplayBeliefState s = reconstructor.reconstruct(LocalDate.now(), Instant.now());
        assertThat(s.getTickerBullish().get("GOOD")).isEqualTo(0.99);
    }

    @Test
    void reconstruct_handlesNullDeltaAsZero() {
        BeliefMutationLog row = mut("TICKER", "X", 0);
        row.setMutationDelta(null);
        Mockito.when(repo.findByCreatedAtBetween(any(), any())).thenReturn(List.of(row));
        ReplayBeliefState s = reconstructor.reconstruct(LocalDate.now(), Instant.now());
        assertThat(s.getTickerBullish().get("X")).isEqualTo(0.5);
    }
}
