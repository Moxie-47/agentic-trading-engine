package com.agentic.trading.beliefs.decay;

import com.agentic.trading.beliefs.entity.MarketBeliefState;
import com.agentic.trading.beliefs.repository.MarketBeliefStateRepository;
import com.agentic.trading.beliefs.repository.SectorBeliefStateRepository;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

/**
 * Exponential decay of every belief toward 0.5 (maximum uncertainty).
 *
 *     confidence_new = 0.5 + (confidence_old - 0.5) * e^(-lambda * minutes)
 *
 * Runs every minute. Default lambda = 0.0001 from application.yml — at that
 * rate a confidence of 0.9 decays to ~0.5 over many hours, but rapidly enough
 * that stale signals stop driving trades.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ConfidenceDecayService {

    private final MarketBeliefStateRepository marketRepo;
    private final SectorBeliefStateRepository sectorRepo;
    private final TickerBeliefStateRepository tickerRepo;

    @Value("${trading.belief.decay-lambda:0.0001}")
    private double lambda;

    @Scheduled(fixedRate = 60_000)
    @Transactional
    public void applyDecay() {
        Instant now = Instant.now();

        MarketBeliefState market = marketRepo.findSingleton();
        double mAge = minutesSince(market.getUpdatedAt(), now);
        market.setBullishConfidence(decay(market.getBullishConfidence(), mAge));
        market.setBearishConfidence(decay(market.getBearishConfidence(), mAge));
        market.setVolatilityConfidence(decay(market.getVolatilityConfidence(), mAge));
        marketRepo.save(market);

        sectorRepo.findAll().forEach(s -> {
            double age = minutesSince(s.getUpdatedAt(), now);
            s.setMomentumConfidence(decay(s.getMomentumConfidence(), age));
            s.setSentimentConfidence(decay(s.getSentimentConfidence(), age));
            sectorRepo.save(s);
        });

        tickerRepo.findActiveWithinHours(6).forEach(t -> {
            double age = minutesSince(t.getUpdatedAt(), now);
            t.setBullishConfidence(decay(t.getBullishConfidence(), age));
            t.setBearishConfidence(decay(t.getBearishConfidence(), age));
            if (t.getContradictionScore() != null && t.getContradictionScore() > 0) {
                t.setContradictionScore(Math.max(0, t.getContradictionScore() * Math.exp(-lambda * 10 * age)));
            }
            tickerRepo.save(t);
        });

        log.debug("[DECAY] applied. lambda={}", lambda);
    }

    private double decay(double confidence, double ageMinutes) {
        return 0.5 + (confidence - 0.5) * Math.exp(-lambda * ageMinutes);
    }

    private double minutesSince(Instant past, Instant now) {
        if (past == null) return 0;
        return Duration.between(past, now).toSeconds() / 60.0;
    }
}
