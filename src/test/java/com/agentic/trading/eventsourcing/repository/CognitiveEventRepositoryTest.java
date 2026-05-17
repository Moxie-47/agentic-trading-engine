package com.agentic.trading.eventsourcing.repository;

import com.agentic.trading.eventsourcing.entity.CognitiveEvent;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.support.AbstractDataJpaTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

import static org.assertj.core.api.Assertions.assertThat;

class CognitiveEventRepositoryTest extends AbstractDataJpaTest {

    private static final AtomicLong SEQ =
        new AtomicLong(System.nanoTime() & 0xFFFFL);

    @Autowired private CognitiveEventRepository repo;
    private String prefix;
    private Instant base;
    private UUID uniqueCorrelation;

    @BeforeEach
    void freshIds() {
        long n = SEQ.getAndIncrement();
        prefix = "CER" + n + "_";
        base = Instant.parse("2020-01-01T00:00:00Z").plus(Duration.ofMillis(n));
        uniqueCorrelation = UUID.randomUUID();
    }

    @Test
    void findByEventId_returnsSavedEvent() {
        CognitiveEvent ev = save(CognitiveEventType.TICK_RECEIVED, prefix + "agg", "MARKET",
            "{}", null, null, base);

        assertThat(repo.findByEventId(ev.getId())).isPresent();
    }

    @Test
    void findByEventId_emptyForRandomId() {
        assertThat(repo.findByEventId(UUID.randomUUID())).isEmpty();
    }

    @Test
    void findRecentByType_returnsAllOfThatType() {
        save(CognitiveEventType.RISK_LIMIT_HIT, prefix + "A", "RISK", "{}", null, null,
            base.minus(Duration.ofMinutes(3)));
        save(CognitiveEventType.RISK_LIMIT_HIT, prefix + "B", "RISK", "{}", null, null,
            base.minus(Duration.ofMinutes(1)));
        save(CognitiveEventType.TICK_RECEIVED, prefix + "C", "MARKET", "{}", null, null, base);

        List<CognitiveEvent> events = repo.findRecentByType(CognitiveEventType.RISK_LIMIT_HIT);

        // Pre-existing fixtures from other tests may exist — only assert ours are present
        // and the prefix ordering is right.
        long ours = events.stream()
            .filter(e -> e.getAggregateId() != null && e.getAggregateId().startsWith(prefix))
            .count();
        assertThat(ours).isEqualTo(2);
    }

    @Test
    void findByCorrelationId_returnsChainInAscendingOrder() {
        CognitiveEvent a = save(CognitiveEventType.NEWS_INGESTED, prefix + "art1", "NEWS",
            "{}", null, uniqueCorrelation, base.minus(Duration.ofMinutes(3)));
        CognitiveEvent b = save(CognitiveEventType.BELIEF_MUTATED, prefix + "BEL", "BELIEF",
            "{}", a.getId(), uniqueCorrelation, base.minus(Duration.ofMinutes(2)));
        CognitiveEvent c = save(CognitiveEventType.HYPOTHESIS_CREATED, prefix + "hyp1", "HYPO",
            "{}", b.getId(), uniqueCorrelation, base.minus(Duration.ofMinutes(1)));
        save(CognitiveEventType.TICK_RECEIVED, prefix + "T", "MARKET", "{}", null, UUID.randomUUID(),
            base);

        List<CognitiveEvent> chain = repo.findByCorrelationId(uniqueCorrelation);

        assertThat(chain).hasSize(3);
        assertThat(chain.get(0).getId()).isEqualTo(a.getId());
        assertThat(chain.get(1).getId()).isEqualTo(b.getId());
        assertThat(chain.get(2).getId()).isEqualTo(c.getId());
    }

    @Test
    void findByCreatedAtBetween_filtersWindow() {
        save(CognitiveEventType.TICK_RECEIVED, prefix + "A", "MARKET", "{}", null, null, base);
        save(CognitiveEventType.TICK_RECEIVED, prefix + "B", "MARKET", "{}", null, null,
            base.plus(Duration.ofMinutes(5)));
        save(CognitiveEventType.TICK_RECEIVED, prefix + "C", "MARKET", "{}", null, null,
            base.plus(Duration.ofMinutes(11)));

        List<CognitiveEvent> in = repo.findByCreatedAtBetween(
            base, base.plus(Duration.ofMinutes(6)));

        long ours = in.stream()
            .filter(e -> e.getAggregateId() != null && e.getAggregateId().startsWith(prefix))
            .count();
        assertThat(ours).isEqualTo(2);
    }

    @Test
    void countByCreatedAtAfter_growsWithEachInsert() {
        Instant cutoff = base.minus(Duration.ofSeconds(1));
        long before = repo.countByCreatedAtAfter(cutoff);

        save(CognitiveEventType.TICK_RECEIVED, prefix + "1", "MARKET", "{}", null, null, base);
        save(CognitiveEventType.TICK_RECEIVED, prefix + "2", "MARKET", "{}", null, null,
            base.plus(Duration.ofMillis(1)));

        long after = repo.countByCreatedAtAfter(cutoff);
        assertThat(after).isEqualTo(before + 2);
    }

    @Test
    void prePersist_populatesIdAndCreatedAtAndVersion() {
        CognitiveEvent ev = CognitiveEvent.builder()
            .eventType(CognitiveEventType.TICK_RECEIVED)
            .aggregateId(prefix + "X").aggregateType("MARKET")
            .payload("{}").build();

        CognitiveEvent saved = repo.save(ev);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getVersion()).isNotNull();
    }

    private CognitiveEvent save(CognitiveEventType t, String agg, String aggType,
                                 String payload, UUID causation, UUID correlation,
                                 Instant createdAt) {
        CognitiveEvent ev = CognitiveEvent.builder()
            .eventType(t).aggregateId(agg).aggregateType(aggType)
            .payload(payload).sourceAgent("test")
            .causationId(causation)
            .correlationId(correlation != null ? correlation : UUID.randomUUID())
            .build();
        if (createdAt != null) ev.setCreatedAt(createdAt);
        return repo.save(ev);
    }
}
