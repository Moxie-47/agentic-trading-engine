package com.agentic.trading.eventsourcing.controller;

import com.agentic.trading.eventsourcing.entity.CognitiveEvent;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.eventsourcing.repository.CognitiveEventRepository;
import com.agentic.trading.exception.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = CognitiveEventController.class)
@Import(GlobalExceptionHandler.class)
class CognitiveEventControllerTest {

    @Autowired private MockMvc mvc;
    @MockBean private CognitiveEventRepository repo;

    @Test
    void recent_returnsLimitedSortedDescByCreatedAt() throws Exception {
        when(repo.findAll()).thenReturn(makeEvents(5));

        mvc.perform(get("/api/cognitive-events").param("limit", "3"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(3))
            // newest first — index 4 is the latest in makeEvents
            .andExpect(jsonPath("$[0].aggregateId").value("evt-4"));
    }

    @Test
    void recent_clampsLimitTo500() throws Exception {
        when(repo.findAll()).thenReturn(makeEvents(750));

        mvc.perform(get("/api/cognitive-events").param("limit", "9999"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(500));
    }

    @Test
    void recent_clampsLimitToMinimum1() throws Exception {
        when(repo.findAll()).thenReturn(makeEvents(5));

        mvc.perform(get("/api/cognitive-events").param("limit", "0"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void recent_filtersByValidType() throws Exception {
        when(repo.findRecentByType(eq(CognitiveEventType.TICK_RECEIVED)))
            .thenReturn(makeEvents(2));

        mvc.perform(get("/api/cognitive-events")
                .param("type", "TICK_RECEIVED")
                .param("limit", "10"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void recent_invalidTypeFallsThroughToFindAll() throws Exception {
        when(repo.findAll()).thenReturn(makeEvents(2));

        mvc.perform(get("/api/cognitive-events").param("type", "NOT_A_REAL_TYPE"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void chain_returnsByCorrelationId() throws Exception {
        UUID corr = UUID.randomUUID();
        when(repo.findByCorrelationId(eq(corr))).thenReturn(makeEvents(3));

        mvc.perform(get("/api/cognitive-events/chain/" + corr))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(3));
    }

    private List<CognitiveEvent> makeEvents(int n) {
        Instant now = Instant.now();
        List<CognitiveEvent> out = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            out.add(CognitiveEvent.builder()
                .id(UUID.randomUUID())
                .createdAt(now.plus(Duration.ofMillis(i)))
                .eventType(CognitiveEventType.TICK_RECEIVED)
                .aggregateId("evt-" + i)
                .aggregateType("MARKET")
                .payload("{}")
                .correlationId(UUID.randomUUID())
                .version((long) i)
                .build());
        }
        return out;
    }
}
