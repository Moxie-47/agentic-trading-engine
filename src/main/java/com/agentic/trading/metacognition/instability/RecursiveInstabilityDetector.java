package com.agentic.trading.metacognition.instability;

import com.agentic.trading.beliefs.entity.BeliefMutationLog;
import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.BeliefMutationLogRepository;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.eventsourcing.publisher.CognitiveEventPublisher;
import com.agentic.trading.eventsourcing.repository.CognitiveEventRepository;
import com.agentic.trading.metacognition.entity.InstabilityEvent;
import com.agentic.trading.metacognition.repository.InstabilityEventRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

/**
 * Detects pathologies and records InstabilityEvent rows:
 *   - CONFIDENCE_OSCILLATION: ticker's bullish_confidence flips sign 3+
 *     times in 10 min -> force confidences to 0.5 + bump contradiction.
 *   - EVENT_STORM: >100 cognitive events / minute -> log critical.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RecursiveInstabilityDetector {

    private final BeliefMutationLogRepository mutationLogRepo;
    private final CognitiveEventRepository eventRepo;
    private final TickerBeliefStateRepository tickerRepo;
    private final InstabilityEventRepository instabilityRepo;
    private final CognitiveEventPublisher eventPublisher;

    @Scheduled(fixedRate = 60_000, initialDelay = 90_000)
    @Transactional
    public void detect() {
        detectOscillation();
        detectEventStorm();
    }

    private void detectOscillation() {
        Instant since = Instant.now().minus(10, ChronoUnit.MINUTES);
        for (TickerBeliefState t : tickerRepo.findAll()) {
            List<BeliefMutationLog> recent = mutationLogRepo
                .findByBeliefKeyAndFieldMutatedAndCreatedAtAfter(
                    t.getSymbol(), "bullish_confidence", since);
            if (recent.size() < 4) continue;
            int alternations = 0;
            for (int i = 1; i < recent.size(); i++) {
                Double d1 = recent.get(i - 1).getMutationDelta();
                Double d2 = recent.get(i).getMutationDelta();
                if (d1 == null || d2 == null) continue;
                if ((d1 > 0 && d2 < 0) || (d1 < 0 && d2 > 0)) alternations++;
            }
            if (alternations >= 3) {
                t.setBullishConfidence(0.5);
                t.setBearishConfidence(0.5);
                t.setContradictionScore(Math.min(0.8, (t.getContradictionScore() == null ? 0 : t.getContradictionScore()) + 0.2));
                tickerRepo.save(t);
                InstabilityEvent ev = InstabilityEvent.builder()
                    .instabilityType("CONFIDENCE_OSCILLATION")
                    .affectedBeliefs(new String[] { t.getSymbol() })
                    .amplitude((double) alternations)
                    .durationMinutes(10)
                    .build();
                instabilityRepo.save(ev);
                eventPublisher.publish(CognitiveEventType.CONTRADICTION_DETECTED,
                    t.getSymbol(), "INSTABILITY",
                    Map.of("type", "CONFIDENCE_OSCILLATION",
                           "symbol", t.getSymbol(),
                           "alternations", alternations),
                    "RecursiveInstabilityDetector", null);
                log.warn("[INSTABILITY] oscillation on {} alts={}", t.getSymbol(), alternations);
            }
        }
    }

    private void detectEventStorm() {
        Instant since = Instant.now().minus(1, ChronoUnit.MINUTES);
        long count = eventRepo.countByCreatedAtAfter(since);
        if (count > 100) {
            log.error("[INSTABILITY] EVENT STORM: {} events / minute", count);
            instabilityRepo.save(InstabilityEvent.builder()
                .instabilityType("EVENT_STORM")
                .amplitude((double) count)
                .durationMinutes(1)
                .build());
        }
    }
}
