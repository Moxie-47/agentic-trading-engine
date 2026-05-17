package com.agentic.trading.eventsourcing.entity;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class CognitiveEventEntityTest {

    @Test
    void prePersist_populatesUuidAndCreatedAt_andVersion() {
        CognitiveEvent ev = CognitiveEvent.builder()
            .eventType(CognitiveEventType.TICK_RECEIVED)
            .aggregateId("A").aggregateType("B").payload("{}").build();

        ev.prePersist();

        assertThat(ev.getId()).isNotNull();
        assertThat(ev.getCreatedAt()).isNotNull();
        assertThat(ev.getVersion()).isPositive();
    }

    @Test
    void prePersist_keepsProvidedValues() {
        UUID id = UUID.randomUUID();
        Instant when = Instant.parse("2026-05-17T00:00:00Z");
        CognitiveEvent ev = CognitiveEvent.builder()
            .id(id).createdAt(when).version(123L)
            .eventType(CognitiveEventType.TICK_RECEIVED)
            .aggregateId("A").aggregateType("B").payload("{}").build();

        ev.prePersist();

        assertThat(ev.getId()).isEqualTo(id);
        assertThat(ev.getCreatedAt()).isEqualTo(when);
        assertThat(ev.getVersion()).isEqualTo(123L);
    }

    @Test
    void cognitiveEventId_equalityByIdAndCreatedAt() {
        UUID id = UUID.randomUUID();
        Instant when = Instant.now();
        CognitiveEvent.CognitiveEventId a = new CognitiveEvent.CognitiveEventId(id, when);
        CognitiveEvent.CognitiveEventId b = new CognitiveEvent.CognitiveEventId(id, when);
        CognitiveEvent.CognitiveEventId c = new CognitiveEvent.CognitiveEventId(UUID.randomUUID(), when);

        assertThat(a).isEqualTo(b);
        assertThat(a).isNotEqualTo(c);
        assertThat(a.hashCode()).isEqualTo(b.hashCode());
    }
}
