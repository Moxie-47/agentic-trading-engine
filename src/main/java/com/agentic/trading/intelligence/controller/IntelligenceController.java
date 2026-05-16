package com.agentic.trading.intelligence.controller;

import com.agentic.trading.constant.ApiPaths;
import com.agentic.trading.intelligence.entity.SearchResult;
import com.agentic.trading.intelligence.entity.SearchSession;
import com.agentic.trading.intelligence.repository.SearchResultRepository;
import com.agentic.trading.intelligence.repository.SearchSessionRepository;
import com.agentic.trading.intelligence.trigger.SearchTriggerEvaluator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping(ApiPaths.INTELLIGENCE)
@RequiredArgsConstructor
public class IntelligenceController {

    private final SearchSessionRepository sessionRepository;
    private final SearchResultRepository resultRepository;
    private final SearchTriggerEvaluator triggerEvaluator;

    @PostMapping("/search")
    public Map<String, Object> manualSearch(@RequestParam("ticker") String ticker) {
        triggerEvaluator.manualTrigger(ticker);
        return Map.of("status", "triggered", "ticker", ticker);
    }

    @GetMapping("/sessions")
    public List<SearchSession> sessions(@RequestParam(defaultValue = "20") int limit) {
        return sessionRepository.findRecent(PageRequest.of(0, Math.max(1, Math.min(200, limit))));
    }

    @GetMapping("/session/{id}/results")
    public List<SearchResult> results(@PathVariable String id) {
        return resultRepository.findBySessionIdOrderByCreatedAtAsc(UUID.fromString(id));
    }
}
