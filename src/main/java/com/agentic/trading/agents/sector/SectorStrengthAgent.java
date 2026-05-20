package com.agentic.trading.agents.sector;

import com.agentic.trading.agents.core.AbstractCognitiveAgent;
import com.agentic.trading.beliefs.entity.SectorBeliefState;
import com.agentic.trading.beliefs.repository.SectorBeliefStateRepository;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Set;

/**
 * Periodically nudges sector momentum toward 0.5 if no recent data,
 * widening uncertainty when there's silence. Real sector strength logic
 * arrives once per-sector candle baskets are wired (Phase 7+).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SectorStrengthAgent extends AbstractCognitiveAgent {

    private final SectorBeliefStateRepository sectorRepo;

    @Override public String agentId() { return "sector-strength-agent"; }
    @Override public String displayName() { return "Sector Strength Agent"; }

    @Override
    public Set<CognitiveEventType> subscribedEventTypes() {
        return Set.of(CognitiveEventType.CANDLE_COMPLETED, CognitiveEventType.NEWS_INGESTED);
    }

    @Override
    @Scheduled(fixedRate = 10_000, initialDelay = 20_000)
    public void evaluate() {
        if (!isWithinMarketHours()) return;
        try {
            for (SectorBeliefState s : sectorRepo.findAll()) {
                if (s.getMomentumConfidence() > 0.55) {
                    mutateSector(s.getSectorName(), -0.01,
                        "passive decay toward 0.5 (no fresh signal)", null);
                } else if (s.getMomentumConfidence() < 0.45) {
                    mutateSector(s.getSectorName(), +0.01,
                        "passive decay toward 0.5 (no fresh signal)", null);
                }
            }
        } catch (Exception e) {
            log.warn("[{}] evaluate err: {}", agentId(), e.getMessage());
        } finally {
            cooldownManager.startCooldown(agentId());
        }
    }
}
