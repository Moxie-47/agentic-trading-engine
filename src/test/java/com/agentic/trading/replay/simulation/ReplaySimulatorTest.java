package com.agentic.trading.replay.simulation;

import com.agentic.trading.replay.dto.CognitionTimeline;
import com.agentic.trading.replay.dto.TimelineEvent;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ReplaySimulatorTest {

    private final ReplaySimulator sim = new ReplaySimulator();

    private CognitionTimeline make(TimelineEvent... events) {
        return CognitionTimeline.builder()
            .date(LocalDate.of(2026, 5, 17))
            .fromTime(LocalTime.of(9, 15))
            .toTime(LocalTime.of(15, 30))
            .totalEvents(events.length)
            .events(List.of(events))
            .build();
    }

    private TimelineEvent ev(String source) {
        return TimelineEvent.builder()
            .timestamp(Instant.parse("2026-05-17T09:30:00Z"))
            .category("COGNITIVE").eventType("BELIEF_MUTATED")
            .aggregateId("TICKER:ABC").summary(source).source(source).build();
    }

    @Test
    void withoutAgent_filtersOutMatchingSource() {
        CognitionTimeline out = sim.withoutAgent(
            make(ev("agentA"), ev("agentB"), ev("agentA")), "agentA");
        assertThat(out.getEvents()).hasSize(1);
        assertThat(out.getEvents().get(0).getSource()).isEqualTo("agentB");
        assertThat(out.getTotalEvents()).isEqualTo(1);
        assertThat(out.getDate()).isEqualTo(LocalDate.of(2026, 5, 17));
    }

    @Test
    void withoutAgent_caseInsensitiveMatch() {
        CognitionTimeline out = sim.withoutAgent(make(ev("AgentA"), ev("agentB")), "agenta");
        assertThat(out.getEvents()).hasSize(1);
        assertThat(out.getEvents().get(0).getSource()).isEqualTo("agentB");
    }

    @Test
    void withoutAgent_preservesEventsWithNullSource() {
        TimelineEvent withNull = TimelineEvent.builder()
            .timestamp(Instant.parse("2026-05-17T09:30:00Z"))
            .category("NEWS").eventType("NEWS_INGESTED")
            .aggregateId("NEWS:1").summary("t").source(null).build();
        CognitionTimeline out = sim.withoutAgent(make(withNull, ev("agentA")), "agentA");
        assertThat(out.getEvents()).hasSize(1);
        assertThat(out.getEvents().get(0).getSource()).isNull();
    }

    @Test
    void withoutAgent_emptyInputEmptyOutput() {
        CognitionTimeline out = sim.withoutAgent(make(), "any");
        assertThat(out.getEvents()).isEmpty();
        assertThat(out.getTotalEvents()).isZero();
    }
}
