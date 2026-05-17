package com.agentic.trading.execution.repository;

import com.agentic.trading.execution.entity.DailyRiskStats;
import com.agentic.trading.support.AbstractDataJpaTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class DailyRiskStatsRepositoryTest extends AbstractDataJpaTest {

    @Autowired private DailyRiskStatsRepository repo;

    @Test
    void save_andFindByTradingDate() {
        LocalDate today = LocalDate.now();
        DailyRiskStats s = DailyRiskStats.builder()
            .tradingDate(today)
            .realizedPnl(123.45).unrealizedPnl(0.0).maxDrawdown(0.0)
            .positionsOpened(2).positionsClosed(1).killSwitchHit(false)
            .build();
        repo.save(s);
        Optional<DailyRiskStats> found = repo.findByTradingDate(today);
        assertThat(found).isPresent();
        assertThat(found.get().getRealizedPnl()).isEqualTo(123.45);
    }

    @Test
    void findByTradingDate_emptyForUnknownDate() {
        assertThat(repo.findByTradingDate(LocalDate.of(2099, 1, 1))).isEmpty();
    }

    @Test
    void prePersist_setsUpdatedAt() {
        DailyRiskStats s = DailyRiskStats.builder()
            .tradingDate(LocalDate.now().minusDays(1))
            .realizedPnl(0.0).build();
        DailyRiskStats saved = repo.saveAndFlush(s);
        assertThat(saved.getUpdatedAt()).isNotNull();
    }
}
