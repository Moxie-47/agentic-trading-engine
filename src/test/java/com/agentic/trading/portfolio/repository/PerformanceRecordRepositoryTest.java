package com.agentic.trading.portfolio.repository;

import com.agentic.trading.portfolio.entity.PerformanceRecord;
import com.agentic.trading.support.AbstractDataJpaTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PerformanceRecordRepositoryTest extends AbstractDataJpaTest {

    @Autowired private PerformanceRecordRepository repo;

    private PerformanceRecord row(LocalDate d, double pnl) {
        return PerformanceRecord.builder()
            .tradingDate(d).realizedPnl(pnl).unrealizedPnl(0.0)
            .tradesCount(5).winCount(3).lossCount(2)
            .avgWin(50.0).avgLoss(-25.0).profitFactor(2.0)
            .marketRegime("TREND_UP").build();
    }

    @Test
    void findByTradingDate_returnsExisting() {
        LocalDate today = LocalDate.now();
        repo.save(row(today, 123.45));
        assertThat(repo.findByTradingDate(today)).isPresent();
        assertThat(repo.findByTradingDate(today).get().getRealizedPnl()).isEqualTo(123.45);
    }

    @Test
    void findByTradingDate_emptyForUnknown() {
        assertThat(repo.findByTradingDate(LocalDate.of(2099, 12, 31))).isEmpty();
    }

    @Test
    void findAllByOrderByTradingDateDesc_newestFirst() {
        repo.save(row(LocalDate.now().minusDays(2), 10.0));
        repo.save(row(LocalDate.now(), 30.0));
        repo.save(row(LocalDate.now().minusDays(1), 20.0));
        List<PerformanceRecord> all = repo.findAllByOrderByTradingDateDesc();
        assertThat(all).extracting(PerformanceRecord::getRealizedPnl)
            .containsExactly(30.0, 20.0, 10.0);
    }
}
