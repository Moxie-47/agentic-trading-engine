package com.agentic.trading.execution.controller;

import com.agentic.trading.constant.ApiPaths;
import com.agentic.trading.execution.entity.DailyRiskStats;
import com.agentic.trading.execution.entity.Position;
import com.agentic.trading.execution.lifecycle.PositionState;
import com.agentic.trading.execution.repository.DailyRiskStatsRepository;
import com.agentic.trading.execution.repository.PositionRepository;
import com.agentic.trading.execution.safety.KillSwitchService;
import com.agentic.trading.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequiredArgsConstructor
public class ExecutionController {

    private final PositionRepository positionRepository;
    private final DailyRiskStatsRepository riskStatsRepository;
    private final KillSwitchService killSwitchService;

    @GetMapping(ApiPaths.POSITIONS)
    public List<Position> all() { return positionRepository.findAll(); }

    @GetMapping(ApiPaths.POSITIONS + "/open")
    public List<Position> open() {
        return positionRepository.findByStateIn(
            List.of(PositionState.ENTERING, PositionState.ACTIVE, PositionState.WEAKENING, PositionState.EXITING));
    }

    @GetMapping(ApiPaths.POSITIONS + "/{id}")
    public Position byId(@PathVariable String id) {
        return positionRepository.findById(UUID.fromString(id))
            .orElseThrow(() -> new NotFoundException("position not found: " + id));
    }

    @PostMapping(ApiPaths.EXECUTION + "/kill-switch")
    public Map<String, Object> trip(@RequestParam(defaultValue = "manual") String reason) {
        killSwitchService.trip(reason);
        return Map.of("status", "TRIPPED", "reason", reason);
    }

    @DeleteMapping(ApiPaths.EXECUTION + "/kill-switch")
    public Map<String, Object> reset() {
        killSwitchService.reset();
        return Map.of("status", "RESET");
    }

    @GetMapping(ApiPaths.EXECUTION + "/kill-switch")
    public Map<String, Object> status() {
        return Map.of("tripped", killSwitchService.isTripped(),
                      "reason", killSwitchService.getTripReason());
    }

    @GetMapping(ApiPaths.POSITIONS + "/closed/today")
    public List<Position> closedToday() {
        Instant start = Instant.now().truncatedTo(ChronoUnit.DAYS);
        Instant end = start.plus(1, ChronoUnit.DAYS);
        return positionRepository.findClosedBetween(start, end);
    }

    @GetMapping(ApiPaths.EXECUTION + "/risk-stats/today")
    public DailyRiskStats riskStatsToday() {
        return riskStatsRepository.findByTradingDate(LocalDate.now())
            .orElse(DailyRiskStats.builder()
                .tradingDate(LocalDate.now())
                .realizedPnl(0.0).unrealizedPnl(0.0).maxDrawdown(0.0)
                .positionsOpened(0).positionsClosed(0).killSwitchHit(false)
                .build());
    }
}
