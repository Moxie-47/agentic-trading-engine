package com.agentic.trading.beliefs.entity;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Pure unit tests for the belief entity lifecycle callbacks.
 * Verifies the {@code @PrePersist}/{@code @PreUpdate} hooks set defaults
 * (id, createdAt, version increment) without spinning Hibernate.
 */
class BeliefEntityLifecycleTest {

    @Test
    void marketBeliefState_touchSetsUpdatedAtAndIncrementsVersion() {
        MarketBeliefState s = new MarketBeliefState();
        assertThat(s.getConfidenceVersion()).isZero();
        assertThat(s.getUpdatedAt()).isNull();

        s.touch();

        assertThat(s.getUpdatedAt()).isNotNull();
        assertThat(s.getConfidenceVersion()).isEqualTo(1L);
    }

    @Test
    void marketBeliefState_touchHandlesNullVersion() {
        MarketBeliefState s = new MarketBeliefState();
        s.setConfidenceVersion(null);

        s.touch();

        assertThat(s.getConfidenceVersion()).isEqualTo(1L);
    }

    @Test
    void sectorBeliefState_touchAdvancesVersion() {
        SectorBeliefState s = new SectorBeliefState();
        s.setSectorName("IT");
        Long before = s.getConfidenceVersion();

        s.touch();
        s.touch();

        assertThat(s.getConfidenceVersion()).isEqualTo(before + 2);
        assertThat(s.getUpdatedAt()).isNotNull();
    }

    @Test
    void tickerBeliefState_defaultsAreCenterUncertainty() {
        TickerBeliefState t = new TickerBeliefState();

        assertThat(t.getBullishConfidence()).isEqualTo(0.5);
        assertThat(t.getBearishConfidence()).isEqualTo(0.5);
        assertThat(t.getVolumeConfidence()).isEqualTo(0.5);
        assertThat(t.getNewsSentiment()).isEqualTo(0.5);
        assertThat(t.getContradictionScore()).isZero();
        assertThat(t.getSupportingBeliefs()).isEqualTo("[]");
        assertThat(t.getInvalidatingBeliefs()).isEqualTo("[]");
    }

    @Test
    void tickerBeliefState_touchIncrementsAndStampsTime() {
        TickerBeliefState t = new TickerBeliefState();
        t.setSymbol("RELIANCE");

        Instant t0 = Instant.now();
        t.touch();

        assertThat(t.getUpdatedAt()).isAfterOrEqualTo(t0);
        assertThat(t.getConfidenceVersion()).isEqualTo(1L);
    }

    @Test
    void beliefMutationLog_prePersistAssignsIdAndTimestamp() {
        BeliefMutationLog row = BeliefMutationLog.builder()
            .beliefType("TICKER")
            .beliefKey("RELIANCE")
            .fieldMutated("bullish_confidence")
            .oldValue(0.5).newValue(0.6).mutationDelta(0.1)
            .mutationSource("test")
            .build();

        assertThat(row.getId()).isNull();
        assertThat(row.getCreatedAt()).isNull();

        row.prePersist();

        assertThat(row.getId()).isNotNull();
        assertThat(row.getCreatedAt()).isNotNull();
    }

    @Test
    void beliefMutationLog_prePersistPreservesExistingValues() {
        UUID id = UUID.randomUUID();
        Instant ts = Instant.parse("2026-01-01T00:00:00Z");
        BeliefMutationLog row = BeliefMutationLog.builder()
            .id(id).createdAt(ts)
            .beliefType("MARKET").beliefKey("MARKET")
            .fieldMutated("bullish_confidence")
            .mutationSource("test").build();

        row.prePersist();

        assertThat(row.getId()).isEqualTo(id);
        assertThat(row.getCreatedAt()).isEqualTo(ts);
    }

    @Test
    void beliefMutationLog_reasoningTruncatedReturnsEmptyForNull() {
        BeliefMutationLog row = new BeliefMutationLog();
        assertThat(row.reasoningTruncated(10)).isEmpty();
    }

    @Test
    void beliefMutationLog_reasoningTruncatedTrimsLongStrings() {
        BeliefMutationLog row = new BeliefMutationLog();
        row.setReasoning("abcdefghij");

        assertThat(row.reasoningTruncated(20)).isEqualTo("abcdefghij");
        assertThat(row.reasoningTruncated(5)).isEqualTo("abcde…");
    }

    @Test
    void beliefMutationLogId_equalityAndHashByIdAndCreatedAt() {
        UUID id = UUID.randomUUID();
        Instant ts = Instant.now();
        BeliefMutationLog.BeliefMutationLogId a = new BeliefMutationLog.BeliefMutationLogId(id, ts);
        BeliefMutationLog.BeliefMutationLogId b = new BeliefMutationLog.BeliefMutationLogId(id, ts);
        BeliefMutationLog.BeliefMutationLogId c = new BeliefMutationLog.BeliefMutationLogId(UUID.randomUUID(), ts);

        assertThat(a).isEqualTo(b).hasSameHashCodeAs(b);
        assertThat(a).isNotEqualTo(c);
        assertThat(a).isNotEqualTo("not-a-key");
    }
}
