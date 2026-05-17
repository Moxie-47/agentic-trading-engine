package com.agentic.trading.metacognition.repository;

import com.agentic.trading.metacognition.entity.CalibrationReport;
import com.agentic.trading.support.AbstractDataJpaTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class CalibrationReportRepositoryTest extends AbstractDataJpaTest {

    @Autowired private CalibrationReportRepository repo;

    private CalibrationReport row(LocalDate d, String... over) {
        return CalibrationReport.builder()
            .reportDate(d).overallCalibration(0.1)
            .overconfidentAgents(over)
            .underconfidentAgents(new String[]{})
            .unstableBeliefs("[]")
            .recommendedAdjustments("[]")
            .build();
    }

    @Test
    void findAllByOrderByReportDateDesc_newestFirst() {
        repo.save(row(LocalDate.now().minusDays(2), "a1"));
        repo.save(row(LocalDate.now(), "a2"));
        repo.save(row(LocalDate.now().minusDays(1), "a3"));
        List<CalibrationReport> all = repo.findAllByOrderByReportDateDesc();
        assertThat(all).extracting(CalibrationReport::getReportDate)
            .containsExactly(LocalDate.now(),
                LocalDate.now().minusDays(1),
                LocalDate.now().minusDays(2));
    }

    @Test
    void emptyWhenNoRows() {
        assertThat(repo.findAllByOrderByReportDateDesc()).isEmpty();
    }

    @Test
    void save_setsCreatedAtAndId() {
        CalibrationReport r = repo.save(row(LocalDate.now()));
        assertThat(r.getId()).isNotNull();
        assertThat(r.getCreatedAt()).isNotNull();
    }
}
