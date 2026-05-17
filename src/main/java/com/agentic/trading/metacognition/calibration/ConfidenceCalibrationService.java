package com.agentic.trading.metacognition.calibration;

import com.agentic.trading.metacognition.entity.AgentPerformance;
import com.agentic.trading.metacognition.entity.CalibrationReport;
import com.agentic.trading.metacognition.repository.AgentPerformanceRepository;
import com.agentic.trading.metacognition.repository.CalibrationReportRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 16:00 IST cron. Reads today's agent_performance, identifies over/under-
 * confident agents (|avg_confidence - accuracy| > 0.20), saves a
 * CalibrationReport.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ConfidenceCalibrationService {

    private final AgentPerformanceRepository performanceRepo;
    private final CalibrationReportRepository calibrationRepo;

    @Scheduled(cron = "0 0 16 * * MON-FRI", zone = "Asia/Kolkata")
    @Transactional
    public void generateReport() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        List<AgentPerformance> rows = performanceRepo.findByEvaluationDate(today);
        if (rows.isEmpty()) {
            log.info("[CALIBRATION] no agent_performance rows for {}", today);
            return;
        }

        List<String> over = rows.stream()
            .filter(p -> p.getAvgConfidenceAtMutation() != null
                && p.getPredictionAccuracy() != null
                && p.getAvgConfidenceAtMutation() - p.getPredictionAccuracy() > 0.20)
            .map(AgentPerformance::getAgentId).collect(Collectors.toList());
        List<String> under = rows.stream()
            .filter(p -> p.getAvgConfidenceAtMutation() != null
                && p.getPredictionAccuracy() != null
                && p.getPredictionAccuracy() - p.getAvgConfidenceAtMutation() > 0.20)
            .map(AgentPerformance::getAgentId).collect(Collectors.toList());
        double overall = rows.stream()
            .filter(p -> p.getCalibrationError() != null)
            .mapToDouble(AgentPerformance::getCalibrationError)
            .average().orElse(0.0);

        calibrationRepo.save(CalibrationReport.builder()
            .reportDate(today)
            .overallCalibration(overall)
            .overconfidentAgents(over.toArray(new String[0]))
            .underconfidentAgents(under.toArray(new String[0]))
            .unstableBeliefs("[]")
            .recommendedAdjustments("[]")
            .build());

        log.info("[CALIBRATION] overall={} over={} under={}",
            String.format("%.3f", overall), over, under);
    }
}
