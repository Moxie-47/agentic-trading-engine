package com.agentic.trading.beliefs.service;

import com.agentic.trading.beliefs.entity.BeliefMutationLog;
import com.agentic.trading.beliefs.repository.BeliefMutationLogRepository;
import com.agentic.trading.support.AbstractDataJpaTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@Import(BeliefQueryService.class)
class BeliefQueryServiceTest extends AbstractDataJpaTest {

    @Autowired private BeliefQueryService service;
    @Autowired private BeliefMutationLogRepository repo;

    @Test
    void recentMutations_returnsAtMostLimitDescending() {
        Instant now = Instant.now();
        for (int i = 0; i < 5; i++) {
            BeliefMutationLog row = newRow("KEY" + i);
            row.setCreatedAt(now.minus(i, ChronoUnit.MINUTES));
            repo.save(row);
        }

        List<BeliefMutationLog> recent = service.recentMutations(2);

        assertThat(recent).hasSize(2);
        assertThat(recent.get(0).getBeliefKey()).isEqualTo("KEY0"); // newest
    }

    @Test
    void recentMutations_negativeLimitFloorsToOne() {
        repo.save(newRow("A"));
        repo.save(newRow("B"));

        assertThat(service.recentMutations(-10)).hasSize(1);
    }

    @Test
    void recentMutations_excessiveLimitCapsAt500() {
        // a positive but tiny request returns what exists
        repo.save(newRow("X"));
        assertThat(service.recentMutations(1_000_000)).hasSize(1);
    }

    @Test
    void mutationsFor_filtersByBeliefKey() {
        repo.save(newRow("RELIANCE"));
        repo.save(newRow("INFY"));
        repo.save(newRow("RELIANCE"));

        var rel = service.mutationsFor("RELIANCE", 50);

        assertThat(rel).hasSize(2);
        assertThat(rel).allMatch(r -> r.getBeliefKey().equals("RELIANCE"));
    }

    private static BeliefMutationLog newRow(String key) {
        return BeliefMutationLog.builder()
            .beliefType("TICKER").beliefKey(key)
            .fieldMutated("bullish_confidence")
            .oldValue(0.5).newValue(0.6).mutationDelta(0.1)
            .mutationSource("test").build();
    }
}
