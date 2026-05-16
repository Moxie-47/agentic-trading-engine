package com.agentic.trading.beliefs.controller;

import com.agentic.trading.beliefs.entity.MarketBeliefState;
import com.agentic.trading.beliefs.entity.SectorBeliefState;
import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.entity.BeliefMutationLog;
import com.agentic.trading.beliefs.service.BeliefQueryService;
import com.agentic.trading.beliefs.service.BeliefStateService;
import com.agentic.trading.constant.ApiPaths;
import com.agentic.trading.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(ApiPaths.BELIEFS)
@RequiredArgsConstructor
public class BeliefController {

    private final BeliefStateService stateService;
    private final BeliefQueryService queryService;

    @GetMapping("/market")
    public MarketBeliefState market() {
        return stateService.market();
    }

    @GetMapping("/sectors")
    public List<SectorBeliefState> sectors() {
        return stateService.sectors();
    }

    @GetMapping("/sector/{name}")
    public SectorBeliefState sector(@PathVariable String name) {
        return stateService.sector(name)
            .orElseThrow(() -> new NotFoundException("Unknown sector: " + name));
    }

    @GetMapping("/ticker/{symbol}")
    public TickerBeliefState ticker(@PathVariable String symbol) {
        return stateService.ticker(symbol)
            .orElseThrow(() -> new NotFoundException("No belief for symbol: " + symbol));
    }

    @GetMapping("/tickers")
    public List<TickerBeliefState> tickers() {
        return stateService.allTickers();
    }

    @GetMapping("/mutations")
    public List<BeliefMutationLog> mutations(@RequestParam(defaultValue = "50") int limit) {
        return queryService.recentMutations(limit);
    }
}
