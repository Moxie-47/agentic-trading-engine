package com.agentic.trading.execution.orchestration;

import com.agentic.trading.execution.repository.PositionRepository;
import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import com.agentic.trading.hypothesis.lifecycle.HypothesisState;
import com.agentic.trading.hypothesis.repository.TradeHypothesisRepository;
import com.agentic.trading.service.MarketDataService;
import com.agentic.trading.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** Bug 4 — two concurrent enterIfFresh calls must produce exactly one Position. */
class PaperTradingEngineRaceIT extends AbstractIntegrationTest {

    @Autowired private PaperTradingEngine engine;
    @Autowired private TradeHypothesisRepository hypoRepo;
    @Autowired private PositionRepository positionRepo;
    @MockBean private MarketDataService marketDataService;

    @Test
    void enterIfFresh_concurrentRunsCreateExactlyOnePosition() throws Exception {
        when(marketDataService.getLastPrice("RELIANCE")).thenReturn(100.0);

        TradeHypothesis h = TradeHypothesis.builder()
            .id(UUID.randomUUID())
            .symbol("RELIANCE")
            .direction("LONG")
            .confidence(0.85)
            .contradictionScore(0.10)
            .state(HypothesisState.REINFORCED)
            .expectedMovePct(2.0)
            .stopLossHint(99.0)
            .targetHint(102.0)
            .creationReason("race-test")
            .createdAt(Instant.now())
            .updatedAt(Instant.now())
            .confidenceVersion(0L)
            .build();
        hypoRepo.save(h);

        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        CountDownLatch done = new CountDownLatch(2);
        Runnable attempt = () -> {
            try {
                start.await();
                engine.enterIfFresh(h.getId());
            } catch (Exception ignore) {
            } finally {
                done.countDown();
            }
        };
        pool.submit(attempt);
        pool.submit(attempt);
        start.countDown();
        assertThat(done.await(15, TimeUnit.SECONDS)).isTrue();
        pool.shutdown();

        assertThat(positionRepo.countByHypothesisId(h.getId())).isEqualTo(1);
    }
}
