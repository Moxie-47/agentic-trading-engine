package com.agentic.trading.propagation.listener;

import com.agentic.trading.eventsourcing.entity.CognitiveEvent;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.eventsourcing.repository.CognitiveEventRepository;
import com.agentic.trading.eventsourcing.stream.CognitiveEventStreamConsumer;
import com.agentic.trading.propagation.engine.RecursivePropagationEngine;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Listens to the cognitive-events Redis stream. When a BELIEF_MUTATED or
 * SECTOR_SHIFTED event arrives, looks up the source aggregate and triggers
 * recursive propagation across the dependency graph.
 *
 * Re-entrant note: the propagation engine itself emits more BELIEF_MUTATED
 * events, but those carry source="PropagationEngine" — we skip them to
 * prevent infinite loops. Cycle detection in the engine is the secondary
 * safety net.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class BeliefMutationEventListener {

    private final CognitiveEventStreamConsumer streamConsumer;
    private final CognitiveEventRepository eventRepository;
    private final RecursivePropagationEngine propagationEngine;
    private final ObjectMapper objectMapper;

    private static final Set<String> SECTOR_NAMES = Set.of(
        "IT","BANKING","PHARMA","AUTO","ENERGY","FMCG","METAL","REALTY","INFRA"
    );

    @PostConstruct
    public void register() {
        streamConsumer.addListener(this::onCognitiveRecord);
    }

    private void onCognitiveRecord(MapRecord<String, String, String> record) {
        Map<String, String> v = record.getValue();
        String type = v.get("type");
        if (!CognitiveEventType.BELIEF_MUTATED.name().equals(type)
            && !CognitiveEventType.SECTOR_SHIFTED.name().equals(type)) return;

        String source = v.get("sourceAgent");
        if (source != null && source.contains("PropagationEngine")) return;

        UUID eventId;
        try { eventId = UUID.fromString(v.get("eventId")); } catch (Exception e) { return; }

        CognitiveEvent event = eventRepository.findByEventId(eventId).orElse(null);
        if (event == null) return;

        // Extract direction + magnitude from payload
        double delta = extractDelta(event.getPayload());
        if (Math.abs(delta) < 0.005) return;

        String aggregateId = event.getAggregateId();
        String beliefType = inferType(aggregateId, event.getAggregateType());

        UUID correlationId = event.getCorrelationId() != null
            ? event.getCorrelationId() : UUID.randomUUID();

        try {
            propagationEngine.propagate(beliefType, aggregateId, "bullish_confidence",
                delta, 0.8, eventId, correlationId);
        } catch (Exception ex) {
            log.warn("[PROPAGATE] failed for {}:{}: {}", beliefType, aggregateId, ex.getMessage());
        }
    }

    private double extractDelta(String json) {
        if (json == null || json.isBlank()) return 0.0;
        try {
            Map<String, Object> map = objectMapper.readValue(json, new TypeReference<>() {});
            Object delta = map.get("delta");
            if (delta instanceof Number n) return n.doubleValue();
            Object oldV = map.get("old");
            Object newV = map.get("new");
            if (oldV instanceof Number on && newV instanceof Number nn) return nn.doubleValue() - on.doubleValue();
            return 0.0;
        } catch (Exception e) { return 0.0; }
    }

    private String inferType(String aggregateId, String aggregateTypeHint) {
        if (aggregateTypeHint != null && List.of("MARKET","SECTOR","TICKER").contains(aggregateTypeHint)) {
            return aggregateTypeHint;
        }
        if ("MARKET".equals(aggregateId)) return "MARKET";
        if (SECTOR_NAMES.contains(aggregateId)) return "SECTOR";
        return "TICKER";
    }
}
