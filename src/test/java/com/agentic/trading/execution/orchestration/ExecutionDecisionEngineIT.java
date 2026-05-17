package com.agentic.trading.execution.orchestration;

import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.execution.entity.DailyRiskStats;
import com.agentic.trading.execution.entity.ExecutionDecision;
import com.agentic.trading.execution.entity.Position;
import com.agentic.trading.execution.lifecycle.PositionState;
import com.agentic.trading.execution.repository.DailyRiskStatsRepository;
import com.agentic.trading.execution.repository.ExecutionDecisionRepository;
import com.agentic.trading.execution.repository.PositionRepository;
import com.agentic.trading.execution.safety.KillSwitchService;
import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import com.agentic.trading.hypothesis.lifecycle.HypothesisState;
import com.agentic.trading.hypothesis.repository.TradeHypothesisRepository;
import com.agentic.trading.support.AbstractIntegrationTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Integration test for ExecutionDecisionEngine. Hits every blocking check using
 * real Postgres + Spring context. Each test sets up its own state and tears down
 * via the after-each cleanup; Flyway clean+migrate runs once per JVM (see
 * AbstractIntegrationTest).
 */
class ExecutionDecisionEngineIT extends AbstractIntegrationTest {

    @Autowired private ExecutionDecisionEngine engine;
    @Autowired private KillSwitchService killSwitch;
    @Autowired private TickerBeliefStateRepository tickerRepo;
    @Autowired private PositionRepository positionRepo;
    @Autowired private DailyRiskStatsRepository riskRepo;
    @Autowired private ExecutionDecisionRepository decisionRepo;
    @Autowired private TradeHypothesisRepository hypoRepo;

    @BeforeEach
    void clean() {
        killSwitch.reset();
    }

    @AfterEach
    void afterEach() {
        killSwitch.reset();
    }

    private TradeHypothesis okHypothesis(String symbol) {
        return TradeHypothesis.builder()
            .id(UUID.randomUUID()).symbol(symbol).direction("LONG")
            .confidence(0.85).contradictionScore(0.10)
            .state(HypothesisState.REINFORCED)
            .expectedMovePct(2.0)
            .stopLossHint(99.0).targetHint(102.0)
            .creationReason("test")
            .createdAt(Instant.now()).updatedAt(Instant.now())
            .confidenceVersion(0L)
            .build();
    }

    private Position openPosition(String symbol) {
        UUID hypId = UUID.randomUUID();
        hypoRepo.save(TradeHypothesis.builder()
            .id(hypId).symbol(symbol).direction("LONG")
            .confidence(0.85).contradictionScore(0.1)
            .state(HypothesisState.REINFORCED)
            .creationReason("test").build());
        return positionRepo.save(Position.builder()
            .symbol(symbol).direction("LONG").quantity(10)
            .entryPrice(100.0).stopLoss(95.0).target(105.0)
            .capitalDeployed(1000.0).state(PositionState.ACTIVE)
            .hypothesisId(hypId).build());
    }

    @Test
    void evaluate_blocks_whenKillSwitchTripped() {
        killSwitch.trip("test trip");
        ExecutionDecision d = engine.evaluate(okHypothesis("RELIANCE"));
        assertThat(d.getDecisionType()).isEqualTo("BLOCKED");
        assertThat(d.getBlockingReason()).contains("Kill switch");
    }

    @Test
    void evaluate_blocks_whenDailyLossLimitHit() {
        riskRepo.save(DailyRiskStats.builder()
            .tradingDate(LocalDate.now()).realizedPnl(-600.0).build());
        ExecutionDecision d = engine.evaluate(okHypothesis("RELIANCE"));
        assertThat(d.getDecisionType()).isEqualTo("BLOCKED");
        assertThat(d.getBlockingReason()).contains("Daily loss");
    }

    @Test
    void evaluate_blocks_whenMaxPositionsReached() {
        for (int i = 0; i < 5; i++) openPosition("SYM" + i);
        ExecutionDecision d = engine.evaluate(okHypothesis("RELIANCE"));
        assertThat(d.getDecisionType()).isEqualTo("BLOCKED");
        assertThat(d.getBlockingReason()).contains("Max positions");
    }

    @Test
    void evaluate_blocks_whenConfidenceBelowThreshold() {
        TradeHypothesis h = okHypothesis("RELIANCE");
        h.setConfidence(0.50);
        ExecutionDecision d = engine.evaluate(h);
        assertThat(d.getDecisionType()).isEqualTo("BLOCKED");
        assertThat(d.getBlockingReason()).contains("Confidence");
    }

    @Test
    void evaluate_blocks_whenContradictionTooHigh() {
        TradeHypothesis h = okHypothesis("RELIANCE");
        h.setContradictionScore(0.50);
        ExecutionDecision d = engine.evaluate(h);
        assertThat(d.getDecisionType()).isEqualTo("BLOCKED");
        assertThat(d.getBlockingReason()).contains("Contradiction");
    }

    @Test
    void evaluate_blocks_whenHypothesisStateNotExecutable() {
        TradeHypothesis h = okHypothesis("RELIANCE");
        h.setState(HypothesisState.WEAKENING);
        ExecutionDecision d = engine.evaluate(h);
        assertThat(d.getDecisionType()).isEqualTo("BLOCKED");
        assertThat(d.getBlockingReason()).contains("not executable");
    }

    @Test
    void evaluate_blocks_whenSectorOverConcentrated() {
        // Two open positions in IT sector
        TickerBeliefState a = new TickerBeliefState();
        a.setSymbol("A"); a.setSectorName("IT");
        tickerRepo.save(a);
        TickerBeliefState b = new TickerBeliefState();
        b.setSymbol("B"); b.setSectorName("IT");
        tickerRepo.save(b);
        TickerBeliefState c = new TickerBeliefState();
        c.setSymbol("C"); c.setSectorName("IT");
        tickerRepo.save(c);
        openPosition("A");
        openPosition("B");
        TradeHypothesis h = okHypothesis("C");
        ExecutionDecision d = engine.evaluate(h);
        assertThat(d.getDecisionType()).isEqualTo("BLOCKED");
        assertThat(d.getBlockingReason()).contains("over-concentrated");
    }

    @Test
    void evaluate_approves_whenAllChecksPass() {
        ExecutionDecision d = engine.evaluate(okHypothesis("RELIANCE"));
        assertThat(d.getDecisionType()).isEqualTo("ENTER");
        assertThat(d.getBlockingReason()).isNull();
        assertThat(d.getReasoning()).contains("All checks passed");
    }
}
