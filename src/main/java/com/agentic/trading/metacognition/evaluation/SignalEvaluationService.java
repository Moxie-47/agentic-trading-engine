package com.agentic.trading.metacognition.evaluation;

import com.agentic.trading.beliefs.entity.MarketBeliefState;
import com.agentic.trading.beliefs.repository.MarketBeliefStateRepository;
import com.agentic.trading.execution.entity.Position;
import com.agentic.trading.execution.repository.PositionRepository;
import com.agentic.trading.metacognition.entity.SignalPerformance;
import com.agentic.trading.metacognition.repository.SignalPerformanceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Weekly signal evaluation: groups the past 7 days of closed positions by
 * entry_confidence bucket, computes accuracy + avg follow-through pct,
 * persists per-regime + ALL aggregates. Replaces the Phase-12 stub with a
 * real correlation of entry signals to realized outcomes.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SignalEvaluationService {

    private final SignalPerformanceRepository repository;
    private final PositionRepository positionRepository;
    private final MarketBeliefStateRepository marketRepo;

    @Scheduled(cron = "0 0 0 * * SUN", zone = "Asia/Kolkata")
    @Transactional
    public void evaluateWeekly() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        Instant from = Instant.now().minus(Duration.ofDays(7));
        Instant to = Instant.now();

        List<Position> closed = positionRepository.findClosedBetween(from, to);
        if (closed.isEmpty()) {
            log.info("[META] no closed positions in last 7d; nothing to evaluate");
            persistEmptyMarker(today);
            return;
        }

        MarketBeliefState market = marketRepo.findSingleton();
        String regime = market.getActiveRegime();

        Map<String, List<Position>> byBucket = closed.stream()
            .filter(p -> p.getEntryConfidence() != null && p.getRealizedPnl() != null)
            .collect(Collectors.groupingBy(this::bucketFor));

        for (Map.Entry<String, List<Position>> e : byBucket.entrySet()) {
            persist(today, e.getKey(), "ALL", e.getValue());
        }

        Map<String, List<Position>> byRegimeAndBucket = new HashMap<>();
        for (Position p : closed) {
            if (p.getEntryConfidence() == null || p.getRealizedPnl() == null) continue;
            String key = regime + "|" + bucketFor(p);
            byRegimeAndBucket.computeIfAbsent(key, k -> new java.util.ArrayList<>()).add(p);
        }
        for (Map.Entry<String, List<Position>> e : byRegimeAndBucket.entrySet()) {
            String[] parts = e.getKey().split("\\|", 2);
            persist(today, parts[1], parts[0], e.getValue());
        }

        log.info("[META] weekly signal eval persisted {} aggregates from {} positions",
            byBucket.size() + byRegimeAndBucket.size(), closed.size());
    }

    private void persist(LocalDate date, String signalType, String regime, List<Position> positions) {
        long wins = positions.stream().filter(p -> p.getRealizedPnl() > 0).count();
        double accuracy = positions.isEmpty() ? 0.0 : (double) wins / positions.size();
        double avgFollowThrough = positions.stream()
            .mapToDouble(p -> {
                double entry = p.getEntryPrice() == null ? 0 : p.getEntryPrice();
                double exit = p.getExitPrice() == null ? entry : p.getExitPrice();
                if (entry == 0) return 0;
                return (exit - entry) / entry * 100;
            })
            .average().orElse(0.0);

        repository.save(SignalPerformance.builder()
            .signalType(signalType)
            .marketRegime(regime)
            .accuracy(accuracy)
            .sampleCount(positions.size())
            .avgFollowThroughPct(avgFollowThrough)
            .evaluationDate(date)
            .build());
    }

    private String bucketFor(Position p) {
        double c = p.getEntryConfidence() == null ? 0 : p.getEntryConfidence();
        if (c >= 0.85) return "ticker_bullish>=0.85";
        if (c >= 0.78) return "ticker_bullish[0.78,0.85)";
        if (c >= 0.72) return "ticker_bullish[0.72,0.78)";
        return "ticker_bullish<0.72";
    }

    private void persistEmptyMarker(LocalDate date) {
        repository.save(SignalPerformance.builder()
            .signalType("no_trades_in_window")
            .marketRegime("ALL")
            .accuracy(0.0)
            .sampleCount(0)
            .avgFollowThroughPct(0.0)
            .evaluationDate(date)
            .build());
    }
}
