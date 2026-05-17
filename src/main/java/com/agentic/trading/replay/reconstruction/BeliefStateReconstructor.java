package com.agentic.trading.replay.reconstruction;

import com.agentic.trading.beliefs.entity.BeliefMutationLog;
import com.agentic.trading.beliefs.repository.BeliefMutationLogRepository;
import com.agentic.trading.replay.dto.ReplayBeliefState;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Replays belief_mutation_log deltas from dayStart up to a target timestamp
 * to reconstruct what the system believed at that point.
 */
@Service
@RequiredArgsConstructor
public class BeliefStateReconstructor {

    private final BeliefMutationLogRepository mutationLogRepo;

    public ReplayBeliefState reconstruct(LocalDate date, Instant upTo) {
        ZoneId ist = ZoneId.of("Asia/Kolkata");
        Instant dayStart = date.atStartOfDay(ist).toInstant();
        List<BeliefMutationLog> mutations = mutationLogRepo.findByCreatedAtBetween(dayStart, upTo);

        Map<String, Double> tickerBullish = new HashMap<>();
        Map<String, Double> sectorMomentum = new HashMap<>();
        double marketBullish = 0.5;
        for (BeliefMutationLog m : mutations) {
            double delta = m.getMutationDelta() == null ? 0 : m.getMutationDelta();
            switch (m.getBeliefType()) {
                case "TICKER" -> tickerBullish.merge(m.getBeliefKey(), delta, Double::sum);
                case "SECTOR" -> sectorMomentum.merge(m.getBeliefKey(), delta, Double::sum);
                case "MARKET" -> marketBullish += delta;
            }
        }
        tickerBullish.replaceAll((k, v) -> clamp(0.5 + v));
        sectorMomentum.replaceAll((k, v) -> clamp(0.5 + v));
        marketBullish = clamp(marketBullish);

        return ReplayBeliefState.builder()
            .timestamp(upTo)
            .marketBullish(marketBullish)
            .sectorMomentum(sectorMomentum)
            .tickerBullish(tickerBullish)
            .mutationsApplied(mutations.size())
            .build();
    }

    private double clamp(double v) { return Math.max(0.05, Math.min(0.99, v)); }
}
