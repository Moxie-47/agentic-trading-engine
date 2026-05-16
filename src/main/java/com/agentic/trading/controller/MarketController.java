package com.agentic.trading.controller;

import com.agentic.trading.constant.ApiPaths;
import com.agentic.trading.entity.Candle;
import com.agentic.trading.repository.CandleRepository;
import com.agentic.trading.service.MarketDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(ApiPaths.MARKET)
@RequiredArgsConstructor
public class MarketController {

    private final MarketDataService marketDataService;
    private final CandleRepository candleRepository;

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of(
            "service", "market",
            "status", "UP",
            "timestamp", Instant.now().toString()
        );
    }

    @GetMapping("/price/{symbol}")
    public Map<String, Object> price(@PathVariable String symbol) {
        Double price = marketDataService.getLastPrice(symbol);
        return Map.of(
            "symbol", symbol,
            "lastPrice", price == null ? "n/a" : price,
            "timestamp", Instant.now().toString()
        );
    }

    @GetMapping("/candles/{symbol}")
    public List<Candle> candles(@PathVariable String symbol,
                                 @RequestParam(defaultValue = "1m") String interval,
                                 @RequestParam(defaultValue = "20") int limit) {
        return candleRepository.findRecentBySymbol(symbol, interval, limit);
    }
}
