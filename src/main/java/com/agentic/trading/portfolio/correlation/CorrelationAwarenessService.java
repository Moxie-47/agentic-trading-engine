package com.agentic.trading.portfolio.correlation;

import com.agentic.trading.beliefs.entity.SectorBeliefState;
import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.SectorBeliefStateRepository;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.constant.WebSocketTopics;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.eventsourcing.publisher.CognitiveEventPublisher;
import com.agentic.trading.execution.entity.Position;
import com.agentic.trading.execution.lifecycle.PositionState;
import com.agentic.trading.execution.repository.PositionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Detects correlated risk: when N>=2 open positions share a sector AND that
 * sector's momentum has degraded, the portfolio is exposed to a single shock.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CorrelationAwarenessService {

    private final PositionRepository positionRepository;
    private final TickerBeliefStateRepository tickerRepo;
    private final SectorBeliefStateRepository sectorRepo;
    private final CognitiveEventPublisher eventPublisher;
    private final SimpMessagingTemplate broker;

    @Scheduled(fixedRate = 90_000, initialDelay = 60_000)
    public void detect() {
        List<Position> open = positionRepository.findByStateIn(
            List.of(PositionState.ENTERING, PositionState.ACTIVE));
        if (open.size() < 2) return;
        Map<String, Integer> bySector = new HashMap<>();
        for (Position p : open) {
            TickerBeliefState t = tickerRepo.findBySymbol(p.getSymbol()).orElse(null);
            if (t != null && t.getSectorName() != null) {
                bySector.merge(t.getSectorName(), 1, Integer::sum);
            }
        }
        bySector.forEach((sector, count) -> {
            if (count >= 2) {
                SectorBeliefState sb = sectorRepo.findBySectorName(sector).orElse(null);
                if (sb == null) return;
                if (sb.getMomentumConfidence() < 0.45) {
                    log.warn("[PORTFOLIO] correlated risk: {} positions in {} but sector momentum {}",
                        count, sector, String.format("%.2f", sb.getMomentumConfidence()));
                    try {
                        eventPublisher.publish(CognitiveEventType.BELIEF_MUTATED,
                            "PORTFOLIO", "PORTFOLIO",
                            Map.of("warning", "CORRELATED_RISK",
                                   "sector", sector,
                                   "positionCount", count,
                                   "sectorMomentum", sb.getMomentumConfidence()),
                            "CorrelationAwarenessService", null);
                        broker.convertAndSend(WebSocketTopics.PORTFOLIO, Map.of(
                            "warning", "CORRELATED_RISK", "sector", sector,
                            "positionCount", count));
                    } catch (Exception ignore) { }
                }
            }
        });
    }
}
