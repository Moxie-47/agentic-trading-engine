package com.agentic.trading.beliefs.service;

import com.agentic.trading.beliefs.entity.SectorBeliefState;
import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.support.AbstractDataJpaTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Import(BeliefStateService.class)
class BeliefStateServiceTest extends AbstractDataJpaTest {

    @Autowired private BeliefStateService service;
    @Autowired private TickerBeliefStateRepository tickerRepo;

    @Test
    void market_returnsTheSeededSingleton() {
        assertThat(service.market()).isNotNull();
        assertThat(service.market().getActiveRegime()).isEqualTo("UNKNOWN");
    }

    @Test
    void sectors_returnsAllNineSeededSectors() {
        assertThat(service.sectors()).hasSize(9)
            .extracting(SectorBeliefState::getSectorName)
            .contains("IT", "BANKING", "PHARMA");
    }

    @Test
    void sector_returnsKnownSector() {
        Optional<SectorBeliefState> it = service.sector("IT");
        assertThat(it).isPresent();
    }

    @Test
    void sector_emptyForUnknown() {
        assertThat(service.sector("CRYPTO")).isEmpty();
    }

    @Test
    void ticker_returnsPersistedTicker() {
        TickerBeliefState t = new TickerBeliefState();
        t.setSymbol("RELIANCE");
        tickerRepo.save(t);

        assertThat(service.ticker("RELIANCE")).isPresent();
        assertThat(service.ticker("MISSING")).isEmpty();
    }

    @Test
    void allTickers_returnsEverythingInTable() {
        TickerBeliefState a = new TickerBeliefState();
        a.setSymbol("A");
        TickerBeliefState b = new TickerBeliefState();
        b.setSymbol("B");
        tickerRepo.save(a);
        tickerRepo.save(b);

        assertThat(service.allTickers())
            .extracting(TickerBeliefState::getSymbol)
            .containsExactlyInAnyOrder("A", "B");
    }
}
