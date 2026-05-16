package com.agentic.trading.service;

import com.agentic.trading.entity.Candle;
import com.agentic.trading.repository.CandleRepository;
import com.agentic.trading.kite.entity.RawTick;
import com.agentic.trading.kite.repository.RawTickRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Reads latest market price for a symbol. Prefers the most recent 1-minute
 * candle close; falls back to the latest raw tick last_price; returns null
 * if no data exists.
 */
@Service
@RequiredArgsConstructor
public class MarketDataService {

    private final CandleRepository candleRepository;
    private final RawTickRepository rawTickRepository;

    public Double getLastPrice(String symbol) {
        Optional<Candle> latestCandle = candleRepository.findLatest(symbol, "1m");
        if (latestCandle.isPresent()) {
            return latestCandle.get().getClose();
        }
        return rawTickRepository.findLatestBySymbol(symbol)
            .map(RawTick::getLastPrice)
            .orElse(null);
    }
}
