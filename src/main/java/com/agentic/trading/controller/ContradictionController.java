package com.agentic.trading.controller;

import com.agentic.trading.constant.ApiPaths;
import com.agentic.trading.eventsourcing.entity.CognitiveEvent;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.eventsourcing.repository.CognitiveEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping(ApiPaths.CONTRADICTIONS)
@RequiredArgsConstructor
public class ContradictionController {

    private final CognitiveEventRepository eventRepository;

    @GetMapping("/recent")
    public List<CognitiveEvent> recent(@RequestParam(defaultValue = "50") int limit) {
        return eventRepository.findRecentByType(CognitiveEventType.CONTRADICTION_DETECTED).stream()
            .limit(Math.max(1, Math.min(500, limit))).toList();
    }
}
