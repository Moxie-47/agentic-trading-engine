package com.agentic.trading.eventsourcing.replay;

import com.agentic.trading.eventsourcing.entity.CognitiveEvent;
import com.agentic.trading.eventsourcing.repository.CognitiveEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Reads historical cognitive events for analysis or replay (Phase 13).
 */
@Service
@RequiredArgsConstructor
public class CognitiveEventReplayer {

    private final CognitiveEventRepository repository;

    public List<CognitiveEvent> eventsBetween(Instant from, Instant to) {
        return repository.findByCreatedAtBetween(from, to);
    }

    public List<CognitiveEvent> eventChain(UUID correlationId) {
        return repository.findByCorrelationId(correlationId);
    }
}
