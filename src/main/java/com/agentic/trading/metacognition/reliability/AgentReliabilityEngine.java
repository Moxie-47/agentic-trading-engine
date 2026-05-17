package com.agentic.trading.metacognition.reliability;

import com.agentic.trading.agents.entity.AgentMutation;
import com.agentic.trading.agents.entity.CognitiveAgentEntity;
import com.agentic.trading.agents.repository.AgentMutationRepository;
import com.agentic.trading.agents.repository.CognitiveAgentRepository;
import com.agentic.trading.beliefs.repository.MarketBeliefStateRepository;
import com.agentic.trading.entity.Candle;
import com.agentic.trading.metacognition.entity.AgentPerformance;
import com.agentic.trading.metacognition.repository.AgentPerformanceRepository;
import com.agentic.trading.repository.CandleRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Evaluates each agent's mutations from today vs subsequent price action.
 * Updates reliability via EMA learning rate 0.10. Runs 15:45 IST daily.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AgentReliabilityEngine {

    private static final int EVAL_WINDOW_MINUTES = 30;
    private static final double LEARNING_RATE = 0.10;

    private final AgentMutationRepository mutationRepo;
    private final CandleRepository candleRepository;
    private final CognitiveAgentRepository agentRepository;
    private final AgentPerformanceRepository performanceRepo;
    private final MarketBeliefStateRepository marketRepo;

    @Scheduled(cron = "0 45 15 * * MON-FRI", zone = "Asia/Kolkata")
    @Transactional
    public void evaluateDaily() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        Instant dayStart = today.atStartOfDay(ZoneId.of("Asia/Kolkata")).toInstant();
        String regime = marketRepo.findSingleton().getActiveRegime();

        Map<String, List<AgentMutation>> byAgent = mutationRepo.findSince(dayStart).stream()
            .collect(Collectors.groupingBy(AgentMutation::getAgentId));

        byAgent.forEach((agentId, mutations) -> {
            int correct = 0, incorrect = 0;
            double avgConf = 0;
            int counted = 0;
            for (AgentMutation m : mutations) {
                if (!"TICKER".equals(m.getBeliefType())) continue;
                Instant checkAt = m.getCreatedAt().plus(EVAL_WINDOW_MINUTES, ChronoUnit.MINUTES);
                if (checkAt.isAfter(Instant.now())) continue;
                List<Candle> candles = candleRepository.findBySymbolAndTimestampBetween(
                    m.getBeliefKey(), m.getCreatedAt(), checkAt, "5m");
                if (candles.size() < 2) continue;
                double priceAtMut = candles.get(0).getClose();
                double priceAtCheck = candles.get(candles.size() - 1).getClose();
                double move = priceAtCheck - priceAtMut;
                boolean wasCorrect = m.getNewConfidence() != null
                    && ((m.getNewConfidence() > 0 && move > 0) || (m.getNewConfidence() < 0 && move < 0));
                if (wasCorrect) correct++; else incorrect++;
                if (m.getNewConfidence() != null) {
                    avgConf += Math.abs(m.getNewConfidence());
                    counted++;
                }
            }
            int total = correct + incorrect;
            if (total == 0) return;
            double accuracy = (double) correct / total;
            double avgConfMut = counted == 0 ? 0 : avgConf / counted;

            CognitiveAgentEntity entity = agentRepository.findById(agentId).orElse(null);
            if (entity != null) {
                double oldRel = entity.getReliabilityScore() == null ? 0.5 : entity.getReliabilityScore();
                double newRel = oldRel * (1 - LEARNING_RATE) + accuracy * LEARNING_RATE;
                entity.setReliabilityScore(Math.max(0.05, Math.min(0.99, newRel)));
                agentRepository.save(entity);
                log.info("[META] {} reliability {} -> {} (accuracy {}%)",
                    agentId, String.format("%.3f", oldRel),
                    String.format("%.3f", newRel),
                    String.format("%.0f", accuracy * 100));
            }
            performanceRepo.save(AgentPerformance.builder()
                .agentId(agentId)
                .evaluationDate(today)
                .marketRegime(regime)
                .mutationsMade(mutations.size())
                .correctlyDirectional(correct)
                .incorrectlyDirectional(incorrect)
                .predictionAccuracy(accuracy)
                .avgConfidenceAtMutation(avgConfMut)
                .calibrationError(Math.abs(avgConfMut - accuracy))
                .build());
        });
    }
}
