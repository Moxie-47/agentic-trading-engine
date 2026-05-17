package com.agentic.trading.eventsourcing.repository;

import com.agentic.trading.eventsourcing.entity.BeliefSnapshot;
import com.agentic.trading.support.AbstractDataJpaTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

class BeliefSnapshotRepositoryTest extends AbstractDataJpaTest {

    private static final AtomicLong SEQ =
        new AtomicLong(System.nanoTime() & 0xFFFFL);

    @Autowired private BeliefSnapshotRepository repo;
    private String myType;
    private Instant base;

    @BeforeEach
    void freshIds() {
        long n = SEQ.getAndIncrement();
        myType = "BSR_FULL_" + n;
        base = Instant.parse("2020-01-01T00:00:00Z").plus(Duration.ofMillis(n));
    }

    @Test
    void findBySnapshotTypeOrderByCreatedAtDesc_returnsDescending() {
        save(myType, base.minus(Duration.ofMinutes(2)), 1L);
        BeliefSnapshot mid = save(myType, base.minus(Duration.ofMinutes(1)), 2L);
        BeliefSnapshot newest = save(myType, base, 3L);
        save("OTHER_" + myType, base, 99L);

        List<BeliefSnapshot> snaps = repo.findBySnapshotTypeOrderByCreatedAtDesc(myType);

        assertThat(snaps).hasSize(3);
        assertThat(snaps.get(0).getId()).isEqualTo(newest.getId());
        assertThat(snaps.get(1).getId()).isEqualTo(mid.getId());
    }

    @Test
    void findBySnapshotType_emptyForUnknownType() {
        save(myType, base, 1L);
        assertThat(repo.findBySnapshotTypeOrderByCreatedAtDesc("DELTA_" + myType)).isEmpty();
    }

    @Test
    void prePersist_populatesIdAndCreatedAt() {
        BeliefSnapshot s = BeliefSnapshot.builder()
            .snapshotType(myType).payload("{}").eventVersion(1L).build();

        BeliefSnapshot saved = repo.save(s);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    private BeliefSnapshot save(String type, Instant at, long version) {
        BeliefSnapshot s = BeliefSnapshot.builder()
            .snapshotType(type).payload("{}").eventVersion(version).build();
        s.setCreatedAt(at);
        return repo.save(s);
    }
}
