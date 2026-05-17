package com.agentic.trading.beliefs.repository;

import com.agentic.trading.beliefs.entity.SectorBeliefState;
import com.agentic.trading.support.AbstractDataJpaTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class SectorBeliefStateRepositoryTest extends AbstractDataJpaTest {

    @Autowired private SectorBeliefStateRepository repo;

    @Test
    void v5MigrationSeedsNineSectors() {
        assertThat(repo.findAll())
            .extracting(SectorBeliefState::getSectorName)
            .containsExactlyInAnyOrder(
                "IT", "BANKING", "PHARMA", "AUTO", "INFRA",
                "ENERGY", "FMCG", "METAL", "REALTY");
    }

    @Test
    void findBySectorName_returnsItSector() {
        Optional<SectorBeliefState> it = repo.findBySectorName("IT");

        assertThat(it).isPresent();
        assertThat(it.get().getMomentumConfidence()).isEqualTo(0.5);
        assertThat(it.get().getFlowDirection()).isEqualTo("NEUTRAL");
    }

    @Test
    void findBySectorName_returnsEmptyForUnknown() {
        assertThat(repo.findBySectorName("CRYPTO")).isEmpty();
    }
}
