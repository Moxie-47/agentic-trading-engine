package com.agentic.trading.hypothesis.lifecycle;

import com.agentic.trading.hypothesis.entity.HypothesisHistory;
import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import com.agentic.trading.hypothesis.repository.HypothesisHistoryRepository;
import com.agentic.trading.hypothesis.repository.TradeHypothesisRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class HypothesisLifecycleManager {

    private final HypothesisHistoryRepository historyRepo;
    private final TradeHypothesisRepository hypothesisRepo;

    @Transactional
    public void log(TradeHypothesis h, HypothesisState from, HypothesisState to,
                     double confidenceBefore, double confidenceAfter, String reason) {
        HypothesisHistory row = HypothesisHistory.builder()
            .hypothesisId(h.getId())
            .stateFrom(from == null ? null : from.name())
            .stateTo(to == null ? null : to.name())
            .confidenceBefore(confidenceBefore)
            .confidenceAfter(confidenceAfter)
            .reason(reason)
            .build();
        historyRepo.save(row);
    }

    @Transactional
    public void invalidate(TradeHypothesis h, String reason) {
        HypothesisState prev = h.getState();
        h.setState(HypothesisState.INVALIDATED);
        h.setInvalidationReason(reason);
        hypothesisRepo.save(h);
        log(h, prev, HypothesisState.INVALIDATED, h.getConfidence(), h.getConfidence(), reason);
    }
}
