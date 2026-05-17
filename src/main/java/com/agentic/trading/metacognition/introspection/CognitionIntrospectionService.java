package com.agentic.trading.metacognition.introspection;

import com.agentic.trading.beliefs.entity.BeliefMutationLog;
import com.agentic.trading.beliefs.entity.TickerBeliefState;
import com.agentic.trading.beliefs.repository.BeliefMutationLogRepository;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.exception.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CognitionIntrospectionService {

    private final TickerBeliefStateRepository tickerRepo;
    private final BeliefMutationLogRepository mutationLogRepo;

    public Map<String, Object> introspectTicker(String symbol) {
        TickerBeliefState ticker = tickerRepo.findBySymbol(symbol)
            .orElseThrow(() -> new NotFoundException("no belief for symbol: " + symbol));
        List<BeliefMutationLog> chain = mutationLogRepo.findByBeliefKey(symbol, PageRequest.of(0, 20));

        List<Map<String, Object>> causeChain = chain.stream().map(m -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("timestamp", m.getCreatedAt());
            row.put("source", m.getMutationSource());
            row.put("field", m.getFieldMutated());
            row.put("delta", m.getMutationDelta());
            row.put("old", m.getOldValue());
            row.put("new", m.getNewValue());
            row.put("reason", m.getReasoning());
            return row;
        }).collect(Collectors.toList());

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("symbol", symbol);
        out.put("currentBullishConfidence", ticker.getBullishConfidence());
        out.put("currentBearishConfidence", ticker.getBearishConfidence());
        out.put("contradictionScore", ticker.getContradictionScore());
        out.put("causeChain", causeChain);
        return out;
    }
}
