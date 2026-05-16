package com.agentic.trading.portfolio.exposure;

import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.execution.entity.Position;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class SectorConcentrationDetector {

    private final TickerBeliefStateRepository tickerRepo;

    public Map<String, Double> exposure(List<Position> positions) {
        Map<String, Double> out = new HashMap<>();
        for (Position p : positions) {
            TickerBeliefState t = tickerRepo.findBySymbol(p.getSymbol()).orElse(null);
            String sector = t != null && t.getSectorName() != null ? t.getSectorName() : "UNKNOWN";
            out.merge(sector, p.getCapitalDeployed(), Double::sum);
        }
        return out;
    }

    public Map<String, Double> percentExposure(Map<String, Double> rupees) {
        double total = rupees.values().stream().mapToDouble(Double::doubleValue).sum();
        if (total == 0) return Map.of();
        Map<String, Double> pct = new HashMap<>();
        rupees.forEach((k, v) -> pct.put(k, v / total));
        return pct;
    }
}
