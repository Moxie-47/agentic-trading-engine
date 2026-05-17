package com.agentic.trading.execution.repository;

import com.agentic.trading.execution.entity.ExecutionDecision;
import com.agentic.trading.support.AbstractDataJpaTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class ExecutionDecisionRepositoryTest extends AbstractDataJpaTest {

    @Autowired private ExecutionDecisionRepository repo;

    @Test
    void save_assignsIdAndCreatedAt() {
        ExecutionDecision d = ExecutionDecision.builder()
            .decisionType("ENTER").symbol("ABC").hypothesisId(UUID.randomUUID())
            .confidence(0.8).reasoning("ok").build();
        ExecutionDecision saved = repo.save(d);
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getCreatedAt()).isNotNull();
    }

    @Test
    void save_blockedReason_persists() {
        ExecutionDecision d = ExecutionDecision.builder()
            .decisionType("BLOCKED").symbol("XYZ").hypothesisId(UUID.randomUUID())
            .confidence(0.5).blockingReason("Confidence too low").build();
        ExecutionDecision saved = repo.save(d);
        ExecutionDecision back = repo.findById(
            new ExecutionDecision.ExecutionDecisionId(saved.getId(), saved.getCreatedAt())).orElseThrow();
        assertThat(back.getBlockingReason()).isEqualTo("Confidence too low");
    }
}
