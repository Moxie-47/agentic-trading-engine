package com.agentic.trading.controller;

import com.agentic.trading.beliefs.entity.MarketBeliefState;
import com.agentic.trading.beliefs.repository.MarketBeliefStateRepository;
import com.agentic.trading.beliefs.repository.SectorBeliefStateRepository;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.eventsourcing.repository.CognitiveEventRepository;
import com.agentic.trading.exception.GlobalExceptionHandler;
import com.agentic.trading.news.repository.NewsArticleRepository;
import com.agentic.trading.propagation.graph.BeliefDependencyGraph;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = SystemHealthController.class)
@Import(GlobalExceptionHandler.class)
class SystemHealthControllerTest {

    @Autowired private MockMvc mvc;
    @MockBean private MarketBeliefStateRepository marketRepo;
    @MockBean private SectorBeliefStateRepository sectorRepo;
    @MockBean private TickerBeliefStateRepository tickerRepo;
    @MockBean private CognitiveEventRepository eventRepo;
    @MockBean private NewsArticleRepository newsRepo;
    @MockBean private BeliefDependencyGraph graph;

    @BeforeEach
    void setUp() {
        MarketBeliefState m = new MarketBeliefState();
        m.setActiveRegime("TREND_UP");
        m.setBullishConfidence(0.7);
        m.setBearishConfidence(0.3);
        m.setVolatilityConfidence(0.4);
        when(marketRepo.findSingleton()).thenReturn(m);
        when(sectorRepo.count()).thenReturn(9L);
        when(tickerRepo.count()).thenReturn(120L);
        when(eventRepo.countByCreatedAtAfter(any())).thenReturn(50L);
        when(graph.allEdges()).thenReturn(List.of());
    }

    @Test
    void health_returnsAggregateMetrics() throws Exception {
        mvc.perform(get("/api/system/health"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"))
            .andExpect(jsonPath("$.timestamp").isString())
            .andExpect(jsonPath("$.market.regime").value("TREND_UP"))
            .andExpect(jsonPath("$.market.bullishConfidence").value(0.7))
            .andExpect(jsonPath("$.sectors").value(9))
            .andExpect(jsonPath("$.tickers").value(120))
            .andExpect(jsonPath("$.events1h").value(50))
            .andExpect(jsonPath("$.graphEdges").value(0));
    }
}
