package com.agentic.trading.portfolio.repository;

import com.agentic.trading.portfolio.entity.PortfolioSnapshot;
import com.agentic.trading.support.AbstractDataJpaTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PortfolioSnapshotRepositoryTest extends AbstractDataJpaTest {

    @Autowired private PortfolioSnapshotRepository repo;

    private PortfolioSnapshot snap(double deployed) {
        return PortfolioSnapshot.builder()
            .totalCapital(5000.0).deployedCapital(deployed).cash(5000.0 - deployed)
            .unrealizedPnl(0.0).realizedPnlToday(0.0)
            .sectorExposure("{}").positionCount(0)
            .maxDrawdown(0.0).winRate(0.0)
            .snapshotAt(Instant.now())
            .build();
    }

    @Test
    void findRecent_pagedNewestFirst() {
        repo.save(snap(100.0));
        try { Thread.sleep(5); } catch (InterruptedException ignored) {}
        repo.save(snap(200.0));
        try { Thread.sleep(5); } catch (InterruptedException ignored) {}
        repo.save(snap(300.0));
        List<PortfolioSnapshot> recent = repo.findRecent(PageRequest.of(0, 10));
        assertThat(recent).hasSize(3);
        assertThat(recent.get(0).getDeployedCapital()).isEqualTo(300.0);
        assertThat(recent.get(2).getDeployedCapital()).isEqualTo(100.0);
    }

    @Test
    void prePersist_assignsIdAndSnapshotAt() {
        PortfolioSnapshot s = PortfolioSnapshot.builder()
            .totalCapital(5000.0).deployedCapital(0.0).cash(5000.0)
            .sectorExposure("{}").positionCount(0).build();
        repo.save(s);
        assertThat(s.getId()).isNotNull();
        assertThat(s.getSnapshotAt()).isNotNull();
    }
}
