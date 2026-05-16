package com.agentic.trading.hypothesis.ranking;

import com.agentic.trading.beliefs.entity.MarketBeliefState;
import com.agentic.trading.beliefs.entity.SectorBeliefState;
import com.agentic.trading.beliefs.repository.MarketBeliefStateRepository;
import com.agentic.trading.beliefs.repository.SectorBeliefStateRepository;
import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import com.agentic.trading.hypothesis.lifecycle.HypothesisState;
import com.agentic.trading.hypothesis.repository.TradeHypothesisRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class HypothesisRanker {

    private final TradeHypothesisRepository repository;
    private final SectorBeliefStateRepository sectorRepo;
    private final MarketBeliefStateRepository marketRepo;

    public List<TradeHypothesis> rankExecutable(int limit) {
        MarketBeliefState market = marketRepo.findSingleton();
        return repository.findByStateIn(List.of(HypothesisState.REINFORCED, HypothesisState.STABLE))
            .stream()
            .sorted(Comparator.comparingDouble(h -> -score(h, market)))
            .limit(limit)
            .toList();
    }

    public double score(TradeHypothesis h, MarketBeliefState market) {
        double conf = h.getConfidence() == null ? 0 : h.getConfidence();
        double contra = h.getContradictionScore() == null ? 0 : h.getContradictionScore();
        double sectorMomentum = sectorRepo.findBySectorName(sectorNameOf(h)).map(SectorBeliefState::getMomentumConfidence).orElse(0.5);
        double marketBullish = market.getBullishConfidence() == null ? 0.5 : market.getBullishConfidence();
        return 0.4 * conf + 0.3 * (1 - contra) + 0.2 * sectorMomentum + 0.1 * marketBullish;
    }

    private String sectorNameOf(TradeHypothesis h) {
        // h carries symbol only; sector lookup must use TickerBeliefState elsewhere — return symbol as fallback.
        return h.getSymbol();
    }
}
