package com.agentic.trading.controller;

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

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ContradictionController.class)
@Import(GlobalExceptionHandler.class)
class ContradictionControllerTest {

    @Autowired private MockMvc mvc;
    @MockBean private CognitiveEventRepository repo;

    private CognitiveEvent ev(String key) {
        return CognitiveEvent.builder()
            .id(UUID.randomUUID()).createdAt(Instant.now())
            .eventType(CognitiveEventType.CONTRADICTION_DETECTED)
            .aggregateId(key).aggregateType("TICKER")
            .sourceAgent("test")
            .build();
    }

    @Test
    void recent_returnsList() throws Exception {
        when(repo.findRecentByType(CognitiveEventType.CONTRADICTION_DETECTED))
            .thenReturn(List.of(ev("A"), ev("B")));
        mvc.perform(get("/api/contradictions/recent"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(2));
    }

    @Test
    void recent_respectsLimit() throws Exception {
        List<CognitiveEvent> many = IntStream.range(0, 10)
            .mapToObj(i -> ev("X" + i)).toList();
        when(repo.findRecentByType(CognitiveEventType.CONTRADICTION_DETECTED))
            .thenReturn(many);
        mvc.perform(get("/api/contradictions/recent?limit=3"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(3));
    }

    @Test
    void recent_clampsLimitTo_atLeastOne() throws Exception {
        when(repo.findRecentByType(CognitiveEventType.CONTRADICTION_DETECTED))
            .thenReturn(List.of(ev("A"), ev("B")));
        mvc.perform(get("/api/contradictions/recent?limit=-50"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.length()").value(1));
    }
}
