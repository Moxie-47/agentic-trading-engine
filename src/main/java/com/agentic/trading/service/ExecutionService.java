package com.agentic.trading.service;

import com.agentic.trading.entity.Order;
import com.agentic.trading.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Phase 1 stub for execution. Real paper/live execution arrives in Phase 10.
 * Keeps a minimal record so the orders table is exercised.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ExecutionService {

    private final OrderRepository orderRepository;

    @Transactional
    public Order placePaperOrder(Order draft) {
        draft.setIsPaper(true);
        draft.setStatus("FILLED");
        draft.setFilledAt(Instant.now());
        Order saved = orderRepository.save(draft);
        log.info("[EXEC] paper order placed id={} symbol={} side={} qty={}",
            saved.getId(), saved.getSymbol(), saved.getSide(), saved.getQuantity());
        return saved;
    }
}
