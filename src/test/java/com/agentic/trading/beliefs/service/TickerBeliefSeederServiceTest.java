package com.agentic.trading.beliefs.service;

import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.support.AbstractDataJpaTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Import;

import static org.assertj.core.api.Assertions.assertThat;

@Import(TickerBeliefSeederService.class)
class TickerBeliefSeederServiceTest extends AbstractDataJpaTest {

    @Autowired private TickerBeliefSeederService seeder;
    @Autowired private TickerBeliefStateRepository tickerRepo;

    @Test
    void seed_populatesAllConfiguredSymbols() {
        long before = tickerRepo.count();
        seeder.seed();

        // Map covers IT(6)+BANK(6)+PHARMA(4)+AUTO(5)+METAL(3)+ENERGY(3)+FMCG(4)+INFRA(2) = 33
        assertThat(tickerRepo.count() - before).isEqualTo(33);
        assertThat(tickerRepo.findBySymbol("RELIANCE"))
            .hasValueSatisfying(t -> assertThat(t.getSectorName()).isEqualTo("ENERGY"));
        assertThat(tickerRepo.findBySymbol("INFY"))
            .hasValueSatisfying(t -> assertThat(t.getSectorName()).isEqualTo("IT"));
    }

    @Test
    void seed_isIdempotent() {
        seeder.seed();
        long after1 = tickerRepo.count();
        seeder.seed();
        long after2 = tickerRepo.count();

        assertThat(after2).isEqualTo(after1);
    }
}
