package com.agentic.trading.execution.exits;

import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.execution.entity.Position;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ContradictionExitEngine {

    private final TickerBeliefStateRepository tickerRepo;

    public boolean shouldExitDueToContradiction(Position p) {
        TickerBeliefState t = tickerRepo.findBySymbol(p.getSymbol()).orElse(null);
        return t != null && t.getContradictionScore() != null && t.getContradictionScore() > 0.5;
    }
}
