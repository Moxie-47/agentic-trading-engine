package com.agentic.trading.eventsourcing.controller;

import com.agentic.trading.constant.ApiPaths;
import com.agentic.trading.eventsourcing.entity.CognitiveEvent;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.eventsourcing.repository.CognitiveEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(ApiPaths.COGNITIVE_EVENTS)
@RequiredArgsConstructor
public class CognitiveEventController {

    private final CognitiveEventRepository repository;

    @GetMapping
    public List<CognitiveEvent> recent(@RequestParam(defaultValue = "100") int limit,
                                        @RequestParam(required = false) String type) {
        if (type != null && !type.isBlank()) {
            try {
                return repository.findRecentByType(CognitiveEventType.valueOf(type)).stream()
                    .limit(Math.max(1, Math.min(500, limit))).toList();
            } catch (IllegalArgumentException ignore) { /* fall through */ }
        }
        return repository.findAll().stream()
            .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
            .limit(Math.max(1, Math.min(500, limit)))
            .toList();
    }

    @GetMapping("/chain/{correlationId}")
    public List<CognitiveEvent> chain(@PathVariable String correlationId) {
        return repository.findByCorrelationId(UUID.fromString(correlationId));
    }
}
