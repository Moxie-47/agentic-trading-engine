package com.agentic.trading.eventsourcing.entity;

import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class BeliefSnapshotEntityTest {

    @Test
    void prePersist_populatesUuidAndCreatedAt() {
        BeliefSnapshot s = BeliefSnapshot.builder()
            .snapshotType("FULL").payload("{}").eventVersion(1L).build();

        s.prePersist();

        assertThat(s.getId()).isNotNull();
        assertThat(s.getCreatedAt()).isNotNull();
    }

    @Test
    void prePersist_keepsProvidedValues() {
        UUID id = UUID.randomUUID();
        Instant when = Instant.parse("2026-05-17T00:00:00Z");
        BeliefSnapshot s = BeliefSnapshot.builder()
            .id(id).createdAt(when)
            .snapshotType("FULL").payload("{}").eventVersion(1L).build();

        s.prePersist();

        assertThat(s.getId()).isEqualTo(id);
        assertThat(s.getCreatedAt()).isEqualTo(when);
    }
}
