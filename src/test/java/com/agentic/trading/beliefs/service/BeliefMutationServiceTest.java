package com.agentic.trading.beliefs.service;

import com.agentic.trading.beliefs.entity.MarketBeliefState;
import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.BeliefMutationLogRepository;
import com.agentic.trading.beliefs.repository.MarketBeliefStateRepository;
import com.agentic.trading.beliefs.repository.SectorBeliefStateRepository;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.support.AbstractIntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Full-Spring integration test for the central mutation pipeline.
 * Exercises: clamp, mutation log, and event/broker side-effects implicitly
 * (broker channel exists in the context; no STOMP subscriber required).
 */
class BeliefMutationServiceTest extends AbstractIntegrationTest {

    @Autowired private BeliefMutationService service;
    @Autowired private MarketBeliefStateRepository marketRepo;
    @Autowired private SectorBeliefStateRepository sectorRepo;
    @Autowired private TickerBeliefStateRepository tickerRepo;
    @Autowired private BeliefMutationLogRepository logRepo;

    @Test
    void mutateMarketBullish_writesAuditRowAndUpdatesBelief() {
        long logsBefore = logRepo.count();
        UUID causation = UUID.randomUUID();

        service.mutateMarketBullish(0.10, 1.0, "agentA", "trend up", causation);

        MarketBeliefState s = marketRepo.findSingleton();
        // delta * reliability * dampening = 0.10 * 1.0 * 0.75 = 0.075
        assertThat(s.getBullishConfidence()).isCloseTo(0.575, org.assertj.core.data.Offset.offset(1e-9));
        assertThat(s.getLastMutationReason()).isEqualTo("trend up");
        assertThat(s.getLastCausationEvent()).isEqualTo(causation);
        assertThat(logRepo.count()).isEqualTo(logsBefore + 1);
    }

    @Test
    void mutateMarketBullish_clampsToMaxConfidence099() {
        // ramp many times with very large delta
        for (int i = 0; i < 50; i++) {
            service.mutateMarketBullish(0.5, 1.0, "agentA", "ramp", null);
        }
        assertThat(marketRepo.findSingleton().getBullishConfidence()).isEqualTo(0.99);
    }

    @Test
    void mutateMarketBearish_clampsToMinConfidence005() {
        for (int i = 0; i < 50; i++) {
            service.mutateMarketBearish(-0.5, 1.0, "agentA", "ramp", null);
        }
        assertThat(marketRepo.findSingleton().getBearishConfidence()).isEqualTo(0.05);
    }

    @Test
    void mutateSectorMomentum_appliesDampeningToKnownSector() {
        service.mutateSectorMomentum("IT", 0.20, 1.0, "agentA", "flow", null);

        var it = sectorRepo.findBySectorName("IT").orElseThrow();
        // 0.5 + 0.20*1.0*0.75 = 0.65
        assertThat(it.getMomentumConfidence()).isCloseTo(0.65, org.assertj.core.data.Offset.offset(1e-9));
    }

    @Test
    void mutateSectorMomentum_isNoOpForUnknownSector() {
        long logsBefore = logRepo.count();
        service.mutateSectorMomentum("DOES_NOT_EXIST", 0.5, 1.0, "x", "x", null);
        assertThat(logRepo.count()).isEqualTo(logsBefore);
    }

    @Test
    void mutateTickerBullish_createsRowOnFirstWrite() {
        assertThat(tickerRepo.findBySymbol("BRANDNEW")).isEmpty();

        service.mutateTickerBullish("BRANDNEW", 0.2, 1.0, "agentA", "reason", null);

        TickerBeliefState t = tickerRepo.findBySymbol("BRANDNEW").orElseThrow();
        assertThat(t.getBullishConfidence()).isCloseTo(0.65, org.assertj.core.data.Offset.offset(1e-9));
        assertThat(t.getLastMutationReason()).isEqualTo("reason");
    }

    @Test
    void mutateTickerBearish_appliesDampenedDelta() {
        service.mutateTickerBearish("BRANDNEW2", 0.4, 0.5, "agentA", "reason", null);

        TickerBeliefState t = tickerRepo.findBySymbol("BRANDNEW2").orElseThrow();
        // 0.5 + 0.4*0.5*0.75 = 0.65
        assertThat(t.getBearishConfidence()).isCloseTo(0.65, org.assertj.core.data.Offset.offset(1e-9));
    }

    @Test
    void mutate_recordsCorrectSourceInAuditLog() {
        long before = logRepo.count();
        service.mutateTickerBullish("AUDIT_SYM", 0.1, 1.0, "AgentX", "why", null);
        var rows = logRepo.findAll();

        assertThat(rows).hasSize((int) before + 1);
        assertThat(rows).anyMatch(r -> "AgentX".equals(r.getMutationSource())
            && "AUDIT_SYM".equals(r.getBeliefKey())
            && "bullish_confidence".equals(r.getFieldMutated()));
    }

    @Test
    void mutate_nullSourceStoredAsUnknown() {
        service.mutateTickerBullish("NS", 0.1, 1.0, null, "x", null);
        var rows = logRepo.findAll().stream()
            .filter(r -> "NS".equals(r.getBeliefKey())).toList();
        assertThat(rows).hasSize(1);
        assertThat(rows.get(0).getMutationSource()).isEqualTo("unknown");
    }
}
