package com.agentic.trading.memory.episodic;

import com.agentic.trading.beliefs.entity.MarketBeliefState;
import com.agentic.trading.beliefs.repository.MarketBeliefStateRepository;
import com.agentic.trading.memory.entity.EpisodicMemory;
import com.agentic.trading.memory.repository.EpisodicMemoryRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

/**
 * Records "what happened today and how the system felt about it" as
 * structured memories. Used by Phase 12 meta-cognition to learn
 * regime-specific lessons.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class EpisodicMemoryService {

    private final EpisodicMemoryRepository repository;
    private final MarketBeliefStateRepository marketRepo;
    private final ObjectMapper objectMapper;

    public EpisodicMemory record(String memoryType, String title, Object payload, double importance) {
        MarketBeliefState market = marketRepo.findSingleton();
        EpisodicMemory m = EpisodicMemory.builder()
            .memoryType(memoryType)
            .title(title)
            .payload(serialize(payload))
            .marketRegime(market.getActiveRegime())
            .tradingSession(LocalDate.now())
            .importanceScore(importance)
            .recallCount(0)
            .build();
        return repository.save(m);
    }

    public List<EpisodicMemory> recallByRegime(String regime) {
        return repository.findByMarketRegimeOrderByImportanceScoreDesc(regime);
    }

    public List<EpisodicMemory> recallByType(String type) {
        return repository.findByMemoryTypeOrderByCreatedAtDesc(type);
    }

    private String serialize(Object payload) {
        if (payload == null) return "{}";
        if (payload instanceof String s) return s;
        try { return objectMapper.writeValueAsString(payload); }
        catch (Exception e) { log.warn("memory serialize failed: {}", e.getMessage()); return "{}"; }
    }
}
