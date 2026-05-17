package com.agentic.trading.controller;

import com.agentic.trading.entity.Candle;
import com.agentic.trading.exception.GlobalExceptionHandler;
import com.agentic.trading.repository.CandleRepository;
import com.agentic.trading.service.MarketDataService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = MarketController.class)
@Import(GlobalExceptionHandler.class)
class MarketControllerTest {

    @Autowired private MockMvc mvc;
    @MockBean private MarketDataService marketDataService;
    @MockBean private CandleRepository candleRepository;

    @Test
    void health_returnsUp() throws Exception {
        mvc.perform(get("/api/market/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.service").value("market"))
            .andExpect(jsonPath("$.status").value("UP"))
            .andExpect(jsonPath("$.timestamp").isString());
    }

    @Test
    void price_returnsLastPrice_whenKnown() throws Exception {
        when(marketDataService.getLastPrice("RELIANCE")).thenReturn(1234.5);
        mvc.perform(get("/api/market/price/RELIANCE"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.symbol").value("RELIANCE"))
            .andExpect(jsonPath("$.lastPrice").value(1234.5));
    }

    @Test
    void price_returnsNa_whenUnknown() throws Exception {
        when(marketDataService.getLastPrice("MISSING")).thenReturn(null);
        mvc.perform(get("/api/market/price/MISSING"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.lastPrice").value("n/a"));
    }

    @Test
    void candles_returnsList_fromRepo() throws Exception {
        Candle c = Candle.builder()
            .symbol("RELIANCE").interval("1m").ts(Instant.now())
            .open(100.0).high(101.0).low(99.5).close(100.5)
            .volume(1000L).tickCount(10).build();
        // Mock default method directly — Mockito handles default interface methods.
        when(candleRepository.findRecentBySymbol("RELIANCE", "1m", 20))
            .thenReturn(List.of(c));
        mvc.perform(get("/api/market/candles/RELIANCE?interval=1m&limit=20"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].symbol").value("RELIANCE"))
            .andExpect(jsonPath("$[0].close").value(100.5));
    }
}
