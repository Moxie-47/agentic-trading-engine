package com.agentic.trading.metacognition.evaluation;

import com.agentic.trading.metacognition.entity.SignalPerformance;
import com.agentic.trading.metacognition.repository.SignalPerformanceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;

/**
 * Stub for weekly signal evaluation. Real implementation correlates
 * entry-criteria signatures with realized P&L per regime. Wired so the
 * cron + table exist now; expansion happens later.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SignalEvaluationService {

    private final SignalPerformanceRepository repository;

    @Scheduled(cron = "0 0 0 * * SUN", zone = "Asia/Kolkata")
    public void evaluateWeekly() {
        log.info("[META] weekly signal evaluation - stub for now");
        repository.save(SignalPerformance.builder()
            .signalType("ticker_bullish>0.72")
            .marketRegime("ALL")
            .accuracy(0.0)
            .sampleCount(0)
            .avgFollowThroughPct(0.0)
            .evaluationDate(LocalDate.now(ZoneId.of("Asia/Kolkata")))
            .build());
    }
}
