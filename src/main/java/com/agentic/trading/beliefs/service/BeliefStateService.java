package com.agentic.trading.beliefs.service;

import com.agentic.trading.beliefs.entity.*;
import com.agentic.trading.beliefs.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class BeliefStateService {

    private final MarketBeliefStateRepository marketRepo;
    private final SectorBeliefStateRepository sectorRepo;
    private final TickerBeliefStateRepository tickerRepo;

    public MarketBeliefState market() { return marketRepo.findSingleton(); }

    public List<SectorBeliefState> sectors() { return sectorRepo.findAll(); }

    public Optional<SectorBeliefState> sector(String name) {
        return sectorRepo.findBySectorName(name);
    }

    public Optional<TickerBeliefState> ticker(String symbol) {
        return tickerRepo.findBySymbol(symbol);
    }

    public List<TickerBeliefState> allTickers() { return tickerRepo.findAll(); }
}
