package com.agentic.trading.execution.repository;

import com.agentic.trading.execution.entity.Position;
import com.agentic.trading.execution.lifecycle.PositionState;
import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import com.agentic.trading.hypothesis.repository.TradeHypothesisRepository;
import com.agentic.trading.support.AbstractDataJpaTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class PositionRepositoryTest extends AbstractDataJpaTest {

    @Autowired private PositionRepository repo;
    @Autowired private TradeHypothesisRepository hypoRepo;

    /** Creates a valid parent hypothesis so FK constraint is satisfied. */
    private UUID seedHypothesis() {
        UUID id = UUID.randomUUID();
        hypoRepo.save(TradeHypothesis.builder()
            .id(id).symbol("ABC").direction("LONG")
            .confidence(0.8).contradictionScore(0.1)
            .state(com.agentic.trading.hypothesis.lifecycle.HypothesisState.REINFORCED)
            .creationReason("test").build());
        return id;
    }

    private Position pos(PositionState state, UUID hyp) {
        return Position.builder()
            .symbol("ABC").direction("LONG").quantity(5)
            .entryPrice(100.0).stopLoss(95.0).target(105.0)
            .capitalDeployed(500.0).hypothesisId(hyp).state(state)
            .build();
    }

    @Test
    void save_assignsId_andDefaults() {
        Position p = pos(null, seedHypothesis());
        Position saved = repo.save(p);
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getState()).isEqualTo(PositionState.ENTERING);
        assertThat(saved.getIsPaperTrade()).isTrue();
        assertThat(saved.getUnrealizedPnl()).isEqualTo(0.0);
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    void findByStateIn_filtersByGivenStates() {
        repo.save(pos(PositionState.ACTIVE, seedHypothesis()));
        repo.save(pos(PositionState.CLOSED, seedHypothesis()));
        repo.save(pos(PositionState.ENTERING, seedHypothesis()));
        List<Position> open = repo.findByStateIn(List.of(PositionState.ENTERING, PositionState.ACTIVE));
        assertThat(open).hasSize(2);
    }

    @Test
    void countByStateIn_returnsCount() {
        repo.save(pos(PositionState.ACTIVE, seedHypothesis()));
        repo.save(pos(PositionState.ACTIVE, seedHypothesis()));
        repo.save(pos(PositionState.CLOSED, seedHypothesis()));
        assertThat(repo.countByStateIn(List.of(PositionState.ACTIVE))).isEqualTo(2);
    }

    @Test
    void existsByHypothesisIdAndStateIn_trueWhenOpenExists() {
        UUID hyp = seedHypothesis();
        repo.save(pos(PositionState.ACTIVE, hyp));
        assertThat(repo.existsByHypothesisIdAndStateIn(hyp,
            List.of(PositionState.ENTERING, PositionState.ACTIVE))).isTrue();
    }

    @Test
    void existsByHypothesisIdAndStateIn_falseWhenOnlyClosed() {
        UUID hyp = seedHypothesis();
        Position p = pos(PositionState.CLOSED, hyp);
        p.setClosedAt(Instant.now());
        repo.save(p);
        assertThat(repo.existsByHypothesisIdAndStateIn(hyp,
            List.of(PositionState.ENTERING, PositionState.ACTIVE))).isFalse();
    }

    @Test
    void findByStateAndClosedAtAfter_filtersByTime() {
        Position p = pos(PositionState.STOPPED_OUT, seedHypothesis());
        p.setClosedAt(Instant.now());
        repo.save(p);
        assertThat(repo.findByStateAndClosedAtAfter(PositionState.STOPPED_OUT,
            Instant.now().minus(1, ChronoUnit.HOURS))).hasSize(1);
        assertThat(repo.countByStateAndClosedAtAfter(PositionState.STOPPED_OUT,
            Instant.now().plus(1, ChronoUnit.HOURS))).isZero();
    }

    @Test
    void findClosedBetween_returnsWithinWindow() {
        Position p = pos(PositionState.CLOSED, seedHypothesis());
        p.setClosedAt(Instant.now());
        repo.save(p);
        Instant from = Instant.now().minus(1, ChronoUnit.HOURS);
        Instant to = Instant.now().plus(1, ChronoUnit.HOURS);
        assertThat(repo.findClosedBetween(from, to)).hasSize(1);
    }

    @Test
    void countByHypothesisId_countsAll() {
        UUID hyp = seedHypothesis();
        repo.save(pos(PositionState.ACTIVE, hyp));
        Position closed = pos(PositionState.CLOSED, hyp);
        closed.setClosedAt(Instant.now());
        repo.save(closed);
        assertThat(repo.countByHypothesisId(hyp)).isEqualTo(2);
    }
}
