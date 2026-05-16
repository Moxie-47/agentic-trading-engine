package com.agentic.trading.portfolio.cognition;

import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.constant.WebSocketTopics;
import com.agentic.trading.execution.entity.Position;
import com.agentic.trading.execution.lifecycle.PositionState;
import com.agentic.trading.execution.repository.PositionRepository;
import com.agentic.trading.portfolio.entity.PortfolioSnapshot;
import com.agentic.trading.portfolio.exposure.ExposureBalancer;
import com.agentic.trading.portfolio.exposure.SectorConcentrationDetector;
import com.agentic.trading.portfolio.repository.PortfolioSnapshotRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

/**
 * Snapshots overall portfolio health every 60s: cash/deployed split,
 * sector exposure JSON, per-position unrealized P&L roll-up, avg confidence
 * and contradiction across positions.
 *
 * Exposure warnings + correlated-risk detection are delegated to
 * ExposureBalancer / CorrelationAwarenessService respectively.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PortfolioBeliefService {

    private final PositionRepository positionRepository;
    private final TickerBeliefStateRepository tickerRepo;
    private final PortfolioSnapshotRepository snapshotRepo;
    private final SectorConcentrationDetector sectorDetector;
    private final ExposureBalancer exposureBalancer;
    private final ObjectMapper objectMapper;
    private final SimpMessagingTemplate broker;

    @Value("${trading.portfolio.total-capital:5000}")
    private double totalCapital;

    @Scheduled(fixedRate = 60_000, initialDelay = 60_000)
    @Transactional
    public void evaluatePortfolioHealth() {
        List<Position> open = positionRepository.findByStateIn(
            List.of(PositionState.ENTERING, PositionState.ACTIVE));
        if (open.isEmpty()) return;

        Map<String, Double> sectorExposure = sectorDetector.exposure(open);
        double totalDeployed = open.stream()
            .mapToDouble(p -> p.getCapitalDeployed() == null ? 0 : p.getCapitalDeployed()).sum();
        double unrealizedTotal = open.stream()
            .mapToDouble(p -> p.getUnrealizedPnl() == null ? 0 : p.getUnrealizedPnl()).sum();
        double cash = Math.max(0, totalCapital - totalDeployed);

        exposureBalancer.warnIfOverweight();

        try {
            PortfolioSnapshot snapshot = PortfolioSnapshot.builder()
                .totalCapital(totalCapital)
                .deployedCapital(totalDeployed)
                .cash(cash)
                .unrealizedPnl(unrealizedTotal)
                .realizedPnlToday(0.0)
                .sectorExposure(objectMapper.writeValueAsString(sectorExposure))
                .positionCount(open.size())
                .maxDrawdown(0.0)
                .winRate(0.0)
                .build();
            snapshotRepo.save(snapshot);
            broker.convertAndSend(WebSocketTopics.PORTFOLIO, Map.of(
                "deployed", totalDeployed,
                "cash", cash,
                "unrealized", unrealizedTotal,
                "positions", open.size(),
                "sectors", sectorExposure));
        } catch (Exception e) {
            log.warn("[PORTFOLIO] snapshot error: {}", e.getMessage());
        }
    }
}
