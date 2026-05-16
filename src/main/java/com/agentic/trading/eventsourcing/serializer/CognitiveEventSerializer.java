package com.agentic.trading.eventsourcing.serializer;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Thin wrapper around Jackson for serializing cognitive event payloads.
 * Centralizing this allows future swap to a more compact format.
 */
@Service
@RequiredArgsConstructor
public class CognitiveEventSerializer {

    private final ObjectMapper objectMapper;

    public String serialize(Object payload) {
        if (payload == null) return "{}";
        if (payload instanceof String s) return s;
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (Exception e) {
            throw new IllegalStateException("Serialization failed", e);
        }
    }

    public <T> T deserialize(String json, Class<T> type) {
        try {
            return objectMapper.readValue(json, type);
        } catch (Exception e) {
            throw new IllegalStateException("Deserialization failed", e);
        }
    }
}
