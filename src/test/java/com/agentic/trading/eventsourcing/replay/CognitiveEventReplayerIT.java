package com.agentic.trading.eventsourcing.replay;

import com.agentic.trading.eventsourcing.entity.CognitiveEvent;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.eventsourcing.repository.CognitiveEventRepository;
import com.agentic.trading.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * The replayer is a thin facade over CognitiveEventRepository — IT verifies
 * the integration is wired against a real schema.
 */
class CognitiveEventReplayerIT extends AbstractIntegrationTest {

    @Autowired private CognitiveEventReplayer replayer;
    @Autowired private CognitiveEventRepository repo;

    @Test
    void eventsBetween_returnsAllEventsInWindowAscending() {
        Instant base = Instant.now().minus(Duration.ofMinutes(20));
        save(CognitiveEventType.TICK_RECEIVED, base, UUID.randomUUID());
        save(CognitiveEventType.CANDLE_COMPLETED, base.plus(Duration.ofMinutes(2)), UUID.randomUUID());
        // Out of window
        save(CognitiveEventType.SIGNAL_GENERATED, base.plus(Duration.ofMinutes(30)), UUID.randomUUID());

        List<CognitiveEvent> evs = replayer.eventsBetween(
            base.minus(Duration.ofSeconds(1)), base.plus(Duration.ofMinutes(5)));

        assertThat(evs).hasSize(2);
        assertThat(evs.get(0).getCreatedAt()).isBefore(evs.get(1).getCreatedAt());
    }

    @Test
    void eventsBetween_emptyForEmptyWindow() {
        Instant past = Instant.now().minus(Duration.ofDays(365));
        List<CognitiveEvent> evs = replayer.eventsBetween(past, past.plus(Duration.ofSeconds(1)));
        assertThat(evs).isEmpty();
    }

    @Test
    void eventChain_returnsAllEventsForCorrelation() {
        UUID corr = UUID.randomUUID();
        save(CognitiveEventType.NEWS_INGESTED, Instant.now().minus(Duration.ofMinutes(3)), corr);
        save(CognitiveEventType.BELIEF_MUTATED, Instant.now().minus(Duration.ofMinutes(2)), corr);
        save(CognitiveEventType.HYPOTHESIS_CREATED, Instant.now().minus(Duration.ofMinutes(1)), corr);
        save(CognitiveEventType.TICK_RECEIVED, Instant.now(), UUID.randomUUID());

        List<CognitiveEvent> chain = replayer.eventChain(corr);

        assertThat(chain).hasSize(3);
        assertThat(chain).allMatch(e -> corr.equals(e.getCorrelationId()));
    }

    @Test
    void eventChain_emptyWhenNoMatch() {
        assertThat(replayer.eventChain(UUID.randomUUID())).isEmpty();
    }

    private void save(CognitiveEventType t, Instant at, UUID correlationId) {
        CognitiveEvent ev = CognitiveEvent.builder()
            .eventType(t).aggregateId("agg").aggregateType("AGG")
            .payload("{}").correlationId(correlationId).build();
        ev.setCreatedAt(at);
        repo.save(ev);
    }
}
