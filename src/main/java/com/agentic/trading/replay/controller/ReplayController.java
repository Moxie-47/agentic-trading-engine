package com.agentic.trading.replay.controller;

import com.agentic.trading.beliefs.entity.BeliefMutationLog;
import com.agentic.trading.beliefs.repository.BeliefMutationLogRepository;
import com.agentic.trading.constant.ApiPaths;
import com.agentic.trading.replay.dto.CognitionTimeline;
import com.agentic.trading.replay.dto.ReplayState;
import com.agentic.trading.replay.engine.ReplayEngine;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(ApiPaths.REPLAY)
@RequiredArgsConstructor
public class ReplayController {

    private final ReplayEngine engine;
    private final BeliefMutationLogRepository mutationRepo;

    @GetMapping("/dates")
    public List<LocalDate> dates() { return engine.availableDates(); }

    @GetMapping("/timeline")
    public CognitionTimeline timeline(
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        @RequestParam(defaultValue = "09:15") String from,
        @RequestParam(defaultValue = "15:30") String to
    ) {
        return engine.buildTimeline(date, LocalTime.parse(from), LocalTime.parse(to));
    }

    @GetMapping("/mutations")
    public List<BeliefMutationLog> mutations(
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        @RequestParam(required = false) String ticker
    ) {
        ZoneId ist = ZoneId.of("Asia/Kolkata");
        Instant start = date.atStartOfDay(ist).toInstant();
        Instant end = date.plusDays(1).atStartOfDay(ist).toInstant();
        return mutationRepo.findByCreatedAtBetween(start, end).stream()
            .filter(m -> ticker == null || ticker.equalsIgnoreCase(m.getBeliefKey()))
            .toList();
    }

    @PostMapping("/session")
    public Map<String, String> createSession(
        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return Map.of("sessionId", engine.createStepSession(date));
    }

    @GetMapping("/step/{sessionId}")
    public ReplayState step(@PathVariable String sessionId) {
        return engine.step(sessionId);
    }
}
