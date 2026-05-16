package com.agentic.trading.portfolio.controller;

import com.agentic.trading.constant.ApiPaths;
import com.agentic.trading.execution.entity.Position;
import com.agentic.trading.execution.lifecycle.PositionState;
import com.agentic.trading.execution.repository.PositionRepository;
import com.agentic.trading.portfolio.entity.PerformanceRecord;
import com.agentic.trading.portfolio.entity.PortfolioSnapshot;
import com.agentic.trading.portfolio.exposure.SectorConcentrationDetector;
import com.agentic.trading.portfolio.repository.PerformanceRecordRepository;
import com.agentic.trading.portfolio.repository.PortfolioSnapshotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(ApiPaths.PORTFOLIO)
@RequiredArgsConstructor
public class PortfolioController {

    private final PortfolioSnapshotRepository snapshotRepo;
    private final PerformanceRecordRepository performanceRepo;
    private final PositionRepository positionRepository;
    private final SectorConcentrationDetector sectorDetector;

    @GetMapping("/status")
    public List<PortfolioSnapshot> status() {
        return snapshotRepo.findRecent(PageRequest.of(0, 20));
    }

    @GetMapping("/performance")
    public List<PerformanceRecord> performance() {
        return performanceRepo.findAllByOrderByTradingDateDesc();
    }

    @GetMapping("/sectors")
    public Map<String, Object> sectors() {
        List<Position> open = positionRepository.findByStateIn(
            List.of(PositionState.ENTERING, PositionState.ACTIVE));
        Map<String, Double> exposure = sectorDetector.exposure(open);
        Map<String, Double> pct = sectorDetector.percentExposure(exposure);
        return Map.of("rupees", exposure, "fraction", pct, "openPositions", open.size());
    }
}
