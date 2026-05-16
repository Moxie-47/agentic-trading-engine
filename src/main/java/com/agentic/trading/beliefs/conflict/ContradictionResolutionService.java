package com.agentic.trading.beliefs.conflict;

import com.agentic.trading.beliefs.entity.SectorBeliefState;
import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.SectorBeliefStateRepository;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.eventsourcing.publisher.CognitiveEventPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

/**
 * A contradiction exists when bullish and bearish confidence both exceed a
 * threshold for the same belief, indicating the system holds mutually
 * exclusive views with high certainty. The resolver pulls both back toward
 * 0.5 and records the contradiction so downstream consumers (hypothesis
 * generator, execution gate) can react.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ContradictionResolutionService {

    private final TickerBeliefStateRepository tickerRepo;
    private final SectorBeliefStateRepository sectorRepo;
    private final CognitiveEventPublisher eventPublisher;

    private static final double CONTRADICTION_THRESHOLD = 0.65;
    private static final double RESOLUTION_PULL = 0.10;

    @Scheduled(fixedRate = 30_000)
    @Transactional
    public void detectAndResolve() {
        tickerRepo.findAll().forEach(this::checkTicker);
        sectorRepo.findAll().forEach(this::checkSector);
    }

    private void checkTicker(TickerBeliefState t) {
        if (t.getBullishConfidence() > CONTRADICTION_THRESHOLD
            && t.getBearishConfidence() > CONTRADICTION_THRESHOLD) {
            double oldBull = t.getBullishConfidence();
            double oldBear = t.getBearishConfidence();
            t.setBullishConfidence(Math.max(0.05, oldBull - RESOLUTION_PULL));
            t.setBearishConfidence(Math.max(0.05, oldBear - RESOLUTION_PULL));
            t.setContradictionScore(Math.min(1.0, t.getContradictionScore() + 0.1));
            tickerRepo.save(t);

            eventPublisher.publish(CognitiveEventType.CONTRADICTION_DETECTED,
                t.getSymbol(), "TICKER",
                Map.of("symbol", t.getSymbol(),
                       "bullishBefore", oldBull,
                       "bearishBefore", oldBear,
                       "resolution", "PULLED_TO_CENTER"),
                "ContradictionResolutionService", null);

            log.warn("[CONTRADICTION] {} bull={} bear={} → resolved",
                t.getSymbol(), oldBull, oldBear);
        }
    }

    private void checkSector(SectorBeliefState s) {
        if (s.getMomentumConfidence() > CONTRADICTION_THRESHOLD
            && s.getSentimentConfidence() < (1 - CONTRADICTION_THRESHOLD)) {
            double mom = s.getMomentumConfidence();
            double sent = s.getSentimentConfidence();
            s.setMomentumConfidence(Math.max(0.05, mom - RESOLUTION_PULL));
            s.setContradictionScore(Math.min(1.0, s.getContradictionScore() + 0.1));
            sectorRepo.save(s);

            eventPublisher.publish(CognitiveEventType.CONTRADICTION_DETECTED,
                s.getSectorName(), "SECTOR",
                Map.of("sector", s.getSectorName(),
                       "momentum", mom, "sentiment", sent),
                "ContradictionResolutionService", null);
        }
    }
}
