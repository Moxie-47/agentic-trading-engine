package com.agentic.trading.eventsourcing.publisher;

import com.agentic.trading.constant.StreamNames;
import com.agentic.trading.eventsourcing.entity.CognitiveEvent;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.eventsourcing.repository.CognitiveEventRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Publishes a {@link CognitiveEvent} by:
 *   1. Persisting it to PostgreSQL (immutable cognitive_events hypertable).
 *   2. Adding a record to the Redis Stream "cognitive-events" for async consumers.
 *
 * If a causationId is provided, the new event inherits the causation event's
 * correlationId so a chain of related events can be queried by correlation.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CognitiveEventPublisher {

    private final CognitiveEventRepository repository;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Transactional
    public CognitiveEvent publish(CognitiveEventType type,
                                   String aggregateId,
                                   String aggregateType,
                                   Object payload,
                                   String sourceAgent,
                                   UUID causationId) {

        UUID correlationId = causationId != null
            ? repository.findByEventId(causationId)
                .map(CognitiveEvent::getCorrelationId)
                .orElse(UUID.randomUUID())
            : UUID.randomUUID();

        CognitiveEvent event = CognitiveEvent.builder()
            .eventType(type)
            .aggregateId(truncate(aggregateId, 512))
            .aggregateType(aggregateType)
            .payload(serialize(payload))
            .sourceAgent(sourceAgent)
            .causationId(causationId)
            .correlationId(correlationId)
            .version(System.currentTimeMillis())
            .build();

        repository.save(event);

        try {
            Map<String, String> fields = new HashMap<>();
            fields.put("eventId", event.getId().toString());
            fields.put("type", type.name());
            fields.put("aggregateId", aggregateId);
            fields.put("aggregateType", aggregateType);
            fields.put("correlationId", correlationId.toString());
            if (sourceAgent != null) fields.put("sourceAgent", sourceAgent);
            redisTemplate.opsForStream().add(StreamNames.COGNITIVE_EVENTS, fields);
        } catch (Exception e) {
            log.warn("[EVENT] failed to push to redis stream: {}", e.getMessage());
        }

        return event;
    }

    private String truncate(String value, int maxLen) {
        if (value == null) return "";
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }

    private String serialize(Object payload) {
        if (payload == null) return "{}";
        if (payload instanceof String s) return s;
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            log.error("[EVENT] serialization failed", e);
            return "{}";
        }
    }
}
