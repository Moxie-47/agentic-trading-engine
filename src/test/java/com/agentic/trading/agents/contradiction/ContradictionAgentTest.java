package com.agentic.trading.agents.contradiction;

import com.agentic.trading.agents.orchestration.AgentCooldownManager;
import com.agentic.trading.agents.repository.AgentMutationRepository;
import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.beliefs.service.BeliefMutationService;
import com.agentic.trading.entity.Candle;
import com.agentic.trading.eventsourcing.entity.CognitiveEvent;
import com.agentic.trading.eventsourcing.publisher.CognitiveEventPublisher;
import com.agentic.trading.repository.CandleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.doReturn;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ContradictionAgentTest {

    @Mock TickerBeliefStateRepository tickerRepo;
    @Mock CandleRepository candleRepository;
    @Mock BeliefMutationService beliefMutationService;
    @Mock CognitiveEventPublisher eventPublisher;
    @Mock AgentCooldownManager cooldownManager;
    @Mock SimpMessagingTemplate broker;
    @Mock AgentMutationRepository mutationRepository;

    @Spy @InjectMocks ContradictionAgent agent;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(agent, "beliefMutationService", beliefMutationService);
        ReflectionTestUtils.setField(agent, "eventPublisher", eventPublisher);
        ReflectionTestUtils.setField(agent, "cooldownManager", cooldownManager);
        ReflectionTestUtils.setField(agent, "mutationRepository", mutationRepository);
        ReflectionTestUtils.setField(agent, "broker", broker);
        doReturn(true).when(agent).isWithinMarketHours();
    }

    private TickerBeliefState bullishTicker(String symbol) {
        TickerBeliefState t = new TickerBeliefState();
        t.setSymbol(symbol);
        t.setBullishConfidence(0.85);
        return t;
    }

    private Candle candle(double close) {
        Candle c = new Candle();
        c.setClose(close);
        c.setTs(Instant.now());
        return c;
    }

    @Test
    void mutates_when_not_in_cooldown_and_price_declining() {
        when(cooldownManager.isInCooldown("contradiction-agent")).thenReturn(false);
        when(tickerRepo.findByBullishConfidenceGreaterThan(anyDouble()))
            .thenReturn(List.of(bullishTicker("INFY")));
        when(candleRepository.findRecentBySymbol("INFY", "5m", 10))
            .thenReturn(List.of(candle(100.0), candle(99.8), candle(99.5)));
        when(eventPublisher.publish(any(), any(), any(), any(), any(), any()))
            .thenReturn(new CognitiveEvent());

        agent.evaluate();

        verify(beliefMutationService).mutateTickerBullish(eq("INFY"), doubleThat(d -> d < 0), anyDouble(), any(), any(), any());
        verify(cooldownManager).startCooldown("contradiction-agent");
    }

    @Test
    void does_not_start_cooldown_when_no_contradiction_found() {
        when(tickerRepo.findByBullishConfidenceGreaterThan(anyDouble())).thenReturn(List.of());

        agent.evaluate();

        verify(cooldownManager, never()).startCooldown("contradiction-agent");
    }

    @Test
    void skips_mutation_and_does_not_extend_cooldown_when_in_cooldown() {
        when(cooldownManager.isInCooldown("contradiction-agent")).thenReturn(true);
        when(tickerRepo.findByBullishConfidenceGreaterThan(anyDouble()))
            .thenReturn(List.of(bullishTicker("SBIN")));
        when(candleRepository.findRecentBySymbol("SBIN", "5m", 10))
            .thenReturn(List.of(candle(100.0), candle(99.8), candle(99.5)));

        agent.evaluate();

        verify(beliefMutationService, never()).mutateTickerBullish(any(), anyDouble(), anyDouble(), any(), any(), any());
        verify(cooldownManager, never()).startCooldown("contradiction-agent");
    }

    @Test
    void does_not_mutate_when_price_not_declining_enough() {
        when(tickerRepo.findByBullishConfidenceGreaterThan(anyDouble()))
            .thenReturn(List.of(bullishTicker("TCS")));
        // only -0.1% drop, threshold is -0.30%
        when(candleRepository.findRecentBySymbol("TCS", "5m", 10))
            .thenReturn(List.of(candle(100.0), candle(99.95), candle(99.9)));

        agent.evaluate();

        verify(beliefMutationService, never()).mutateTickerBullish(any(), anyDouble(), anyDouble(), any(), any(), any());
        verify(cooldownManager, never()).startCooldown("contradiction-agent");
    }
}
