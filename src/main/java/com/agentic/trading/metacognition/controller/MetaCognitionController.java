package com.agentic.trading.metacognition.controller;

import com.agentic.trading.constant.ApiPaths;
import com.agentic.trading.metacognition.entity.AgentPerformance;
import com.agentic.trading.metacognition.entity.CalibrationReport;
import com.agentic.trading.metacognition.entity.InstabilityEvent;
import com.agentic.trading.metacognition.entity.SignalPerformance;
import com.agentic.trading.metacognition.evaluation.RegimePerformanceAnalyzer;
import com.agentic.trading.metacognition.introspection.CognitionIntrospectionService;
import com.agentic.trading.metacognition.reliability.AgentPerformanceTracker;
import com.agentic.trading.metacognition.repository.AgentPerformanceRepository;
import com.agentic.trading.metacognition.repository.CalibrationReportRepository;
import com.agentic.trading.metacognition.repository.InstabilityEventRepository;
import com.agentic.trading.metacognition.repository.SignalPerformanceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(ApiPaths.META)
@RequiredArgsConstructor
public class MetaCognitionController {

    private final AgentPerformanceRepository performanceRepo;
    private final CalibrationReportRepository calibrationRepo;
    private final InstabilityEventRepository instabilityRepo;
    private final SignalPerformanceRepository signalRepo;
    private final RegimePerformanceAnalyzer regimeAnalyzer;
    private final AgentPerformanceTracker tracker;
    private final CognitionIntrospectionService introspect;

    @GetMapping("/agents/performance")
    public List<AgentPerformance> agentsPerformance(
        @RequestParam(required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return performanceRepo.findByEvaluationDate(date != null ? date : LocalDate.now());
    }

    @GetMapping("/agents/{id}/accuracy")
    public Map<String, Object> agentAccuracy(@PathVariable String id) {
        return Map.of("agentId", id, "averageAccuracy", tracker.averageAccuracy(id));
    }

    @GetMapping("/calibration/latest")
    public CalibrationReport calibrationLatest() {
        List<CalibrationReport> rs = calibrationRepo.findAllByOrderByReportDateDesc();
        return rs.isEmpty() ? null : rs.get(0);
    }

    @GetMapping("/instability/recent")
    public List<InstabilityEvent> instabilityRecent() {
        return instabilityRepo.findByDetectedAtAfterOrderByDetectedAtDesc(
            Instant.now().minus(7, ChronoUnit.DAYS));
    }

    @GetMapping("/introspect/ticker/{symbol}")
    public Map<String, Object> introspectTicker(@PathVariable String symbol) {
        return introspect.introspectTicker(symbol);
    }

    @GetMapping("/signals/performance")
    public List<SignalPerformance> signals(@RequestParam(defaultValue = "ALL") String regime) {
        return signalRepo.findByMarketRegimeOrderByAccuracyDesc(regime);
    }

    @GetMapping("/regime/{regime}/best-agents")
    public List<AgentPerformance> bestForRegime(@PathVariable String regime,
                                                 @RequestParam(defaultValue = "5") int limit) {
        return regimeAnalyzer.bestAgentsForRegime(regime, limit);
    }
}
