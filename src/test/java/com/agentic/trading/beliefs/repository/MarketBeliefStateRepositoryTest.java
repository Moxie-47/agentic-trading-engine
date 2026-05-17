package com.agentic.trading.beliefs.repository;

import com.agentic.trading.beliefs.entity.MarketBeliefState;
import com.agentic.trading.support.AbstractDataJpaTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import static org.assertj.core.api.Assertions.assertThat;

/** V5 migration seeds a single market_belief_states row via INSERT DEFAULT VALUES. */
class MarketBeliefStateRepositoryTest extends AbstractDataJpaTest {

    @Autowired private MarketBeliefStateRepository repo;

    @Test
    void findSingleton_returnsTheV5SeededRow() {
        MarketBeliefState s = repo.findSingleton();

        assertThat(s).isNotNull();
        assertThat(s.getId()).isPositive();
        assertThat(s.getBullishConfidence()).isEqualTo(0.5);
        assertThat(s.getBearishConfidence()).isEqualTo(0.5);
        assertThat(s.getActiveRegime()).isEqualTo("UNKNOWN");
        assertThat(s.getNiftyTrend()).isEqualTo("NEUTRAL");
    }

    @Test
    void findSingleton_returnsLowestIdWhenMultipleRows() {
        // V5 inserts one row; insert another to confirm "first by id asc" wins.
        MarketBeliefState extra = new MarketBeliefState();
        extra.setActiveRegime("PANIC");
        repo.save(extra);

        MarketBeliefState s = repo.findSingleton();

        assertThat(s.getActiveRegime()).isEqualTo("UNKNOWN");
    }

    @Test
    void findOrdered_returnsRowsSortedByIdAscending() {
        MarketBeliefState extra = new MarketBeliefState();
        extra.setActiveRegime("CHOP");
        repo.save(extra);

        var rows = repo.findOrdered();

        assertThat(rows).hasSizeGreaterThanOrEqualTo(2);
        assertThat(rows).isSortedAccordingTo((a, b) -> Long.compare(a.getId(), b.getId()));
    }
}
