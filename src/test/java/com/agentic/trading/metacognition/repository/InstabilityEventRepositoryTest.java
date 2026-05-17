package com.agentic.trading.metacognition.repository;

import com.agentic.trading.metacognition.entity.InstabilityEvent;
import com.agentic.trading.support.AbstractDataJpaTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class InstabilityEventRepositoryTest extends AbstractDataJpaTest {

    @Autowired private InstabilityEventRepository repo;

    @Test
    void findByDetectedAtAfterOrderByDetectedAtDesc_returnsRecentOnly() {
        repo.save(InstabilityEvent.builder()
            .instabilityType("CONFIDENCE_OSCILLATION")
            .affectedBeliefs(new String[]{"RELIANCE"})
            .amplitude(3.0).durationMinutes(10).build());
        Instant since = Instant.now().minus(1, ChronoUnit.HOURS);
        List<InstabilityEvent> recent = repo.findByDetectedAtAfterOrderByDetectedAtDesc(since);
        assertThat(recent).hasSize(1);
        assertThat(recent.get(0).getInstabilityType()).isEqualTo("CONFIDENCE_OSCILLATION");
        assertThat(recent.get(0).getId()).isNotNull();
        assertThat(recent.get(0).getDetectedAt()).isNotNull();
    }

    @Test
    void findByDetectedAtAfterOrderByDetectedAtDesc_emptyWhenWindowInFuture() {
        repo.save(InstabilityEvent.builder()
            .instabilityType("EVENT_STORM").amplitude(120.0).durationMinutes(1).build());
        assertThat(repo.findByDetectedAtAfterOrderByDetectedAtDesc(
            Instant.now().plus(1, ChronoUnit.HOURS))).isEmpty();
    }
}
