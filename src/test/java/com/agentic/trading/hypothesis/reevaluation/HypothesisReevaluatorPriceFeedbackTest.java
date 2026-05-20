package com.agentic.trading.hypothesis.reevaluation;

import com.agentic.trading.execution.entity.Position;
import com.agentic.trading.execution.lifecycle.PositionState;
import com.agentic.trading.execution.repository.PositionRepository;
import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class HypothesisReevaluatorPriceFeedbackTest {

    private PositionRepository positionRepository;
    private HypothesisReevaluator reevaluator;

    @BeforeEach
    void setUp() {
        // mock all dependencies; only positionRepository matters for these tests
        positionRepository = mock(PositionRepository.class);
        reevaluator = new HypothesisReevaluator(
            mock(com.agentic.trading.hypothesis.repository.TradeHypothesisRepository.class),
            mock(com.agentic.trading.beliefs.repository.TickerBeliefStateRepository.class),
            mock(com.agentic.trading.beliefs.repository.MarketBeliefStateRepository.class),
            mock(com.agentic.trading.eventsourcing.publisher.CognitiveEventPublisher.class),
            mock(com.agentic.trading.hypothesis.lifecycle.HypothesisLifecycleManager.class),
            mock(org.springframework.messaging.simp.SimpMessagingTemplate.class),
            positionRepository
        );
    }

    private TradeHypothesis hypothesis(String symbol) {
        return TradeHypothesis.builder()
            .id(UUID.randomUUID()).symbol(symbol).direction("LONG")
            .confidence(0.82).state(com.agentic.trading.hypothesis.lifecycle.HypothesisState.REINFORCED)
            .build();
    }

    private Position openPosition(UUID hypothesisId, double entryPrice, double currentPrice, double unrealizedPnl, double capitalDeployed) {
        return Position.builder()
            .id(UUID.randomUUID()).hypothesisId(hypothesisId)
            .direction("LONG").entryPrice(entryPrice).currentPrice(currentPrice)
            .unrealizedPnl(unrealizedPnl).capitalDeployed(capitalDeployed)
            .state(PositionState.ACTIVE).symbol("TCS").quantity(7)
            .stopLoss(entryPrice * 0.99).target(entryPrice * 1.02)
            .isPaperTrade(true)
            .build();
    }

    @Test
    void noPenalty_whenNoOpenPosition() {
        TradeHypothesis h = hypothesis("TCS");
        when(positionRepository.findByStateIn(List.of(PositionState.ENTERING, PositionState.ACTIVE)))
            .thenReturn(List.of());

        double result = reevaluator.applyPricePenalty(h, 0.82);

        assertThat(result).isEqualTo(0.82);
    }

    @Test
    void noPenalty_whenPositionIsWinning() {
        TradeHypothesis h = hypothesis("TCS");
        Position pos = openPosition(h.getId(), 2356.0, 2380.0, 168.0, 16492.0);
        when(positionRepository.findByStateIn(List.of(PositionState.ENTERING, PositionState.ACTIVE)))
            .thenReturn(List.of(pos));

        double result = reevaluator.applyPricePenalty(h, 0.85);

        assertThat(result).isEqualTo(0.85);
    }

    @Test
    void penaltyApplied_whenPositionIsLosing() {
        TradeHypothesis h = hypothesis("TCS");
        // -180.60 pnl on 16492 deployed = ~-1.095% return
        Position pos = openPosition(h.getId(), 2356.0, 2330.4, -180.6, 16492.0);
        when(positionRepository.findByStateIn(List.of(PositionState.ENTERING, PositionState.ACTIVE)))
            .thenReturn(List.of(pos));

        double result = reevaluator.applyPricePenalty(h, 0.82);

        // returnPct ≈ -0.01095, penalty = 0.82 * (1 + (-0.01095 * 5)) = 0.82 * 0.94525 ≈ 0.775
        assertThat(result).isLessThan(0.82);
        assertThat(result).isGreaterThan(0.0);
        assertThat(result).isCloseTo(0.775, org.assertj.core.data.Offset.offset(0.005));
    }

    @Test
    void penaltyClampedToZero_onSevereDrawdown() {
        TradeHypothesis h = hypothesis("TCS");
        // -3000 on 10000 deployed = -30% loss
        Position pos = openPosition(h.getId(), 1000.0, 700.0, -3000.0, 10000.0);
        when(positionRepository.findByStateIn(List.of(PositionState.ENTERING, PositionState.ACTIVE)))
            .thenReturn(List.of(pos));

        double result = reevaluator.applyPricePenalty(h, 0.82);

        assertThat(result).isGreaterThanOrEqualTo(0.0);
        assertThat(result).isLessThan(0.82);
    }

    @Test
    void noPenalty_whenPositionBelongsToOtherHypothesis() {
        TradeHypothesis h = hypothesis("TCS");
        Position pos = openPosition(UUID.randomUUID(), 2356.0, 2330.4, -180.6, 16492.0); // different hypothesisId
        when(positionRepository.findByStateIn(List.of(PositionState.ENTERING, PositionState.ACTIVE)))
            .thenReturn(List.of(pos));

        double result = reevaluator.applyPricePenalty(h, 0.82);

        assertThat(result).isEqualTo(0.82);
    }
}
