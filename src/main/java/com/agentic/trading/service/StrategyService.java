package com.agentic.trading.service;

import com.agentic.trading.entity.TradingSignal;
import com.agentic.trading.repository.TradingSignalRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Phase 1 stub. Real strategy / hypothesis evaluation arrives in Phases 6 + 9.
 */
@Service
@RequiredArgsConstructor
public class StrategyService {

    private final TradingSignalRepository signalRepository;

    @Transactional
    public TradingSignal recordSignal(String symbol, String signalType, Double confidence, String reason) {
        TradingSignal signal = TradingSignal.builder()
            .symbol(symbol)
            .signalType(signalType)
            .confidence(confidence)
            .reason(reason)
            .build();
        return signalRepository.save(signal);
    }
}
