package com.agentic.trading.beliefs.repository;

import com.agentic.trading.beliefs.entity.BeliefMutationLog;
import com.agentic.trading.support.AbstractDataJpaTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class BeliefMutationLogRepositoryTest extends AbstractDataJpaTest {

    @Autowired private BeliefMutationLogRepository repo;

    @Test
    void findRecent_ordersByCreatedAtDescendingAndRespectsLimit() {
        Instant now = Instant.now();
        for (int i = 0; i < 5; i++) {
            BeliefMutationLog row = BeliefMutationLog.builder()
                .createdAt(now.minus(i, ChronoUnit.MINUTES))
                .beliefType("TICKER")
                .beliefKey("SYM" + i)
                .fieldMutated("bullish_confidence")
                .oldValue(0.5).newValue(0.5 + i * 0.01).mutationDelta(i * 0.01)
                .mutationSource("test")
                .build();
            repo.save(row);
        }

        List<BeliefMutationLog> page = repo.findRecent(PageRequest.of(0, 3));

        assertThat(page).hasSize(3);
        // newest first → SYM0, SYM1, SYM2
        assertThat(page).extracting(BeliefMutationLog::getBeliefKey)
            .containsExactly("SYM0", "SYM1", "SYM2");
    }

    @Test
    void findByBeliefKey_filtersToOneKey() {
        repo.save(row("RELIANCE", "bullish_confidence"));
        repo.save(row("RELIANCE", "bearish_confidence"));
        repo.save(row("INFY", "bullish_confidence"));

        var rel = repo.findByBeliefKey("RELIANCE", PageRequest.of(0, 50));

        assertThat(rel).hasSize(2);
        assertThat(rel).allMatch(r -> r.getBeliefKey().equals("RELIANCE"));
    }

    @Test
    void findByBeliefKeyAndFieldMutatedAndCreatedAtAfter_appliesAllPredicates() {
        Instant t0 = Instant.now().minus(2, ChronoUnit.HOURS);
        // old → should be filtered
        BeliefMutationLog old = row("RELIANCE", "bullish_confidence");
        old.setCreatedAt(t0);
        repo.save(old);
        // recent → should match
        repo.save(row("RELIANCE", "bullish_confidence"));
        // wrong field → filtered
        repo.save(row("RELIANCE", "bearish_confidence"));
        // wrong key → filtered
        repo.save(row("INFY", "bullish_confidence"));

        var hits = repo.findByBeliefKeyAndFieldMutatedAndCreatedAtAfter(
            "RELIANCE", "bullish_confidence", Instant.now().minus(30, ChronoUnit.MINUTES));

        assertThat(hits).hasSize(1);
        assertThat(hits.get(0).getBeliefKey()).isEqualTo("RELIANCE");
        assertThat(hits.get(0).getFieldMutated()).isEqualTo("bullish_confidence");
    }

    @Test
    void findByCreatedAtBetween_returnsInclusiveRangeAscending() {
        Instant now = Instant.now();
        for (int i = 0; i < 3; i++) {
            BeliefMutationLog r = row("KEY", "f");
            r.setCreatedAt(now.minus(i, ChronoUnit.MINUTES));
            repo.save(r);
        }

        var hits = repo.findByCreatedAtBetween(
            now.minus(3, ChronoUnit.MINUTES), now.plus(1, ChronoUnit.MINUTES));

        assertThat(hits).hasSize(3);
        // ascending
        assertThat(hits).isSortedAccordingTo((a, b) -> a.getCreatedAt().compareTo(b.getCreatedAt()));
    }

    private static BeliefMutationLog row(String key, String field) {
        return BeliefMutationLog.builder()
            .beliefType("TICKER")
            .beliefKey(key)
            .fieldMutated(field)
            .oldValue(0.5).newValue(0.6).mutationDelta(0.1)
            .mutationSource("test")
            .build();
    }
}
