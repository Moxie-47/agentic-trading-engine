package com.agentic.trading.beliefs.repository;

import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.support.AbstractDataJpaTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TickerBeliefStateRepositoryTest extends AbstractDataJpaTest {

    @Autowired private TickerBeliefStateRepository repo;

    @Test
    void saveAndFindBySymbol_returnsPersistedRow() {
        TickerBeliefState t = newTicker("RELIANCE", "ENERGY", 0.5, 0.5);
        repo.save(t);

        var found = repo.findBySymbol("RELIANCE");

        assertThat(found).isPresent();
        assertThat(found.get().getSymbol()).isEqualTo("RELIANCE");
        assertThat(found.get().getSectorName()).isEqualTo("ENERGY");
    }

    @Test
    void findBySymbol_emptyForUnknown() {
        assertThat(repo.findBySymbol("BOGUS")).isEmpty();
    }

    @Test
    void findByBullishConfidenceGreaterThan_filtersByThreshold() {
        repo.save(newTicker("LOW", "IT", 0.4, 0.4));
        repo.save(newTicker("MID", "IT", 0.6, 0.3));
        repo.save(newTicker("HIGH", "IT", 0.9, 0.1));

        List<TickerBeliefState> hits = repo.findByBullishConfidenceGreaterThan(0.55);

        assertThat(hits).extracting(TickerBeliefState::getSymbol)
            .containsExactlyInAnyOrder("MID", "HIGH");
    }

    @Test
    void findByContradictionScoreGreaterThan_filtersByThreshold() {
        TickerBeliefState calm = newTicker("CALM", "IT", 0.5, 0.5);
        calm.setContradictionScore(0.2);
        TickerBeliefState noisy = newTicker("NOISY", "IT", 0.5, 0.5);
        noisy.setContradictionScore(0.8);
        repo.save(calm);
        repo.save(noisy);

        var hits = repo.findByContradictionScoreGreaterThan(0.5);

        assertThat(hits).extracting(TickerBeliefState::getSymbol).containsExactly("NOISY");
    }

    @Test
    void findActiveSince_filtersByUpdatedAt() {
        TickerBeliefState fresh = newTicker("FRESH", "IT", 0.5, 0.5);
        repo.save(fresh);

        // 1h ago should include fresh; future cutoff should exclude.
        assertThat(repo.findActiveSince(Instant.now().minus(1, ChronoUnit.HOURS)))
            .extracting(TickerBeliefState::getSymbol).contains("FRESH");
        assertThat(repo.findActiveSince(Instant.now().plus(1, ChronoUnit.HOURS)))
            .isEmpty();
    }

    @Test
    void findActiveWithinHours_delegatesToFindActiveSince() {
        repo.save(newTicker("X", "IT", 0.5, 0.5));

        assertThat(repo.findActiveWithinHours(6))
            .extracting(TickerBeliefState::getSymbol).contains("X");
    }

    private static TickerBeliefState newTicker(String symbol, String sector, double bull, double bear) {
        TickerBeliefState t = new TickerBeliefState();
        t.setSymbol(symbol);
        t.setSectorName(sector);
        t.setBullishConfidence(bull);
        t.setBearishConfidence(bear);
        return t;
    }
}
