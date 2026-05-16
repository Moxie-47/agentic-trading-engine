package com.agentic.trading.beliefs.controller;

import com.agentic.trading.beliefs.entity.BeliefMutationLog;
import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.BeliefMutationLogRepository;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.constant.ApiPaths;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Extra belief endpoints feeding the Phase 8 dashboard.
 */
@RestController
@RequestMapping(ApiPaths.BELIEFS)
@RequiredArgsConstructor
public class BeliefExtraController {

    private final TickerBeliefStateRepository tickerRepo;
    private final BeliefMutationLogRepository mutationRepo;

    @GetMapping("/heatmap")
    public List<Map<String, Object>> heatmap() {
        return tickerRepo.findAll().stream().map(this::toRow).toList();
    }

    @GetMapping("/mutations/history")
    public List<BeliefMutationLog> history(
        @RequestParam(value = "ticker", required = false) String ticker,
        @RequestParam(value = "date", required = false)
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        ZoneId ist = ZoneId.of("Asia/Kolkata");
        LocalDate d = date != null ? date : LocalDate.now(ist);
        Instant from = d.atStartOfDay(ist).toInstant();
        Instant to   = d.plusDays(1).atStartOfDay(ist).toInstant();
        return mutationRepo.findByCreatedAtBetween(from, to).stream()
            .filter(m -> ticker == null || ticker.equalsIgnoreCase(m.getBeliefKey()))
            .toList();
    }

    private Map<String, Object> toRow(TickerBeliefState t) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("symbol", t.getSymbol());
        row.put("sector", t.getSectorName());
        row.put("bullish", t.getBullishConfidence());
        row.put("bearish", t.getBearishConfidence());
        row.put("contradiction", t.getContradictionScore());
        return row;
    }
}
