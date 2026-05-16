package com.agentic.trading.controller;

import com.agentic.trading.constant.ApiPaths;
import com.agentic.trading.eventsourcing.repository.CognitiveEventRepository;
import com.agentic.trading.beliefs.repository.MarketBeliefStateRepository;
import com.agentic.trading.beliefs.repository.SectorBeliefStateRepository;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.news.repository.NewsArticleRepository;
import com.agentic.trading.propagation.graph.BeliefDependencyGraph;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping(ApiPaths.SYSTEM)
@RequiredArgsConstructor
public class SystemHealthController {

    private final MarketBeliefStateRepository marketRepo;
    private final SectorBeliefStateRepository sectorRepo;
    private final TickerBeliefStateRepository tickerRepo;
    private final CognitiveEventRepository eventRepo;
    private final NewsArticleRepository newsRepo;
    private final BeliefDependencyGraph graph;

    @GetMapping("/health")
    public Map<String, Object> health() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("status", "UP");
        out.put("timestamp", Instant.now().toString());
        var market = marketRepo.findSingleton();
        out.put("market", Map.of(
            "regime", market.getActiveRegime(),
            "bullishConfidence", market.getBullishConfidence(),
            "bearishConfidence", market.getBearishConfidence(),
            "volatilityConfidence", market.getVolatilityConfidence()
        ));
        out.put("sectors", sectorRepo.count());
        out.put("tickers", tickerRepo.count());
        out.put("events1h", eventRepo.countByCreatedAtAfter(Instant.now().minus(1, ChronoUnit.HOURS)));
        out.put("graphEdges", graph.allEdges().size());
        return out;
    }
}
