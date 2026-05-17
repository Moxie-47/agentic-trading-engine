package com.agentic.trading.eventsourcing.serializer;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CognitiveEventSerializerTest {

    private final CognitiveEventSerializer s =
        new CognitiveEventSerializer(new ObjectMapper());

    @Test
    void serialize_nullPayloadProducesEmptyJsonObject() {
        assertThat(s.serialize(null)).isEqualTo("{}");
    }

    @Test
    void serialize_stringPayloadPassedThrough() {
        // The contract: strings are NOT re-quoted — assumed to be pre-serialized JSON.
        assertThat(s.serialize("{\"a\":1}")).isEqualTo("{\"a\":1}");
        assertThat(s.serialize("hello")).isEqualTo("hello");
    }

    @Test
    void serialize_mapPayloadWrittenAsJson() {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("symbol", "RELIANCE");
        payload.put("price", 2500.5);

        String out = s.serialize(payload);

        assertThat(out).contains("\"symbol\":\"RELIANCE\"");
        assertThat(out).contains("\"price\":2500.5");
    }

    @Test
    void deserialize_mapPayloadRoundTrips() {
        String json = "{\"x\":1,\"y\":\"two\"}";
        @SuppressWarnings("unchecked")
        Map<String, Object> map = s.deserialize(json, Map.class);
        assertThat(map).containsEntry("x", 1).containsEntry("y", "two");
    }

    @Test
    void deserialize_invalidJsonThrowsIllegalState() {
        assertThatThrownBy(() -> s.deserialize("not-json", Map.class))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("Deserialization failed");
    }
}
