package com.agentic.trading.metacognition.adaptation;

import com.agentic.trading.agents.entity.CognitiveAgentEntity;
import com.agentic.trading.agents.repository.CognitiveAgentRepository;
import com.agentic.trading.metacognition.entity.CalibrationReport;
import com.agentic.trading.metacognition.repository.CalibrationReportRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Reads latest calibration report, nudges per-agent reliability:
 *   overconfident -> -0.05  (floor 0.20)
 *   underconfident -> +0.03 (ceil 0.90)
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BeliefWeightAdaptationService {

    private final CalibrationReportRepository calibrationRepo;
    private final CognitiveAgentRepository agentRepository;

    @Scheduled(cron = "0 15 16 * * MON-FRI", zone = "Asia/Kolkata")
    @Transactional
    public void adapt() {
        List<CalibrationReport> reports = calibrationRepo.findAllByOrderByReportDateDesc();
        if (reports.isEmpty()) return;
        CalibrationReport latest = reports.get(0);
        if (latest.getOverconfidentAgents() != null) {
            for (String agentId : latest.getOverconfidentAgents()) nudge(agentId, -0.05);
        }
        if (latest.getUnderconfidentAgents() != null) {
            for (String agentId : latest.getUnderconfidentAgents()) nudge(agentId, +0.03);
        }
    }

    private void nudge(String agentId, double delta) {
        CognitiveAgentEntity a = agentRepository.findById(agentId).orElse(null);
        if (a == null) return;
        double cur = a.getReliabilityScore() == null ? 0.5 : a.getReliabilityScore();
        double next = Math.max(0.20, Math.min(0.90, cur + delta));
        a.setReliabilityScore(next);
        agentRepository.save(a);
        log.info("[ADAPT] {} reliability {} -> {}", agentId,
            String.format("%.3f", cur), String.format("%.3f", next));
    }
}
