package com.agentic.trading.metacognition.repository;

import com.agentic.trading.metacognition.entity.SignalPerformance;
import com.agentic.trading.support.AbstractDataJpaTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class SignalPerformanceRepositoryTest extends AbstractDataJpaTest {

    @Autowired private SignalPerformanceRepository repo;

    private SignalPerformance row(String regime, double acc) {
        return SignalPerformance.builder()
            .signalType("ticker_bullish>=0.85")
            .marketRegime(regime).accuracy(acc).sampleCount(10)
            .avgFollowThroughPct(1.5).evaluationDate(LocalDate.now())
            .build();
    }

    @Test
    void findByMarketRegimeOrderByAccuracyDesc_filters_andSorts() {
        repo.save(row("ALL", 0.5));
        repo.save(row("ALL", 0.9));
        repo.save(row("TREND_UP", 0.7));
        List<SignalPerformance> all = repo.findByMarketRegimeOrderByAccuracyDesc("ALL");
        assertThat(all).hasSize(2);
        assertThat(all.get(0).getAccuracy()).isEqualTo(0.9);
        assertThat(all.get(1).getAccuracy()).isEqualTo(0.5);
    }

    @Test
    void emptyForUnknownRegime() {
        assertThat(repo.findByMarketRegimeOrderByAccuracyDesc("MARS")).isEmpty();
    }
}
