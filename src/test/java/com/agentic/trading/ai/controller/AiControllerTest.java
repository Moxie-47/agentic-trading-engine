package com.agentic.trading.ai.controller;

import com.agentic.trading.ai.config.AiProperties;
import com.agentic.trading.ai.dto.ExtractedNewsEvent;
import com.agentic.trading.ai.extraction.NewsEventExtractor;
import com.agentic.trading.exception.GlobalExceptionHandler;
import com.agentic.trading.news.entity.NewsArticle;
import com.agentic.trading.news.repository.NewsArticleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = AiController.class)
@Import(GlobalExceptionHandler.class)
class AiControllerTest {

    @Autowired private MockMvc mvc;
    @MockBean private AiProperties props;
    @MockBean private NewsEventExtractor extractor;
    @MockBean private NewsArticleRepository articleRepository;

    @BeforeEach
    void setUp() {
        when(props.isEnabled()).thenReturn(true);
        when(props.getBaseUrl()).thenReturn("http://localhost:1234/v1");
        when(props.getModelName()).thenReturn("qwen3.5-9b");
        when(props.getTemperature()).thenReturn(0.1);
        when(props.getTimeoutSeconds()).thenReturn(30);
    }

    @Test
    void status_returnsConfigSnapshot() throws Exception {
        mvc.perform(get("/api/ai/status"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.enabled").value(true))
            .andExpect(jsonPath("$.baseUrl").value("http://localhost:1234/v1"))
            .andExpect(jsonPath("$.model").value("qwen3.5-9b"))
            .andExpect(jsonPath("$.temperature").value(0.1))
            .andExpect(jsonPath("$.timeoutSeconds").value(30));
    }

    @Test
    void extract_returnsDisabled_whenAiOff() throws Exception {
        when(props.isEnabled()).thenReturn(false);
        mvc.perform(post("/api/ai/extract?articleId=" + UUID.randomUUID()))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("DISABLED"))
            .andExpect(jsonPath("$.message").value("trading.ai.enabled=false"));
    }

    @Test
    void extract_returns404_whenArticleNotFound() throws Exception {
        when(articleRepository.findRecent(any())).thenReturn(List.of());
        mvc.perform(post("/api/ai/extract?articleId=" + UUID.randomUUID()))
            .andExpect(status().isNotFound());
    }

    @Test
    void extract_returnsExtractedEvent_whenSucceeds() throws Exception {
        UUID id = UUID.randomUUID();
        NewsArticle a = NewsArticle.builder()
            .id(id).scrapedAt(Instant.now())
            .sourceName("rss").title("Title").content("Body").url("https://x").build();
        when(articleRepository.findRecent(any())).thenReturn(List.of(a));
        when(extractor.extract(any(), any())).thenReturn(Optional.of(
            ExtractedNewsEvent.builder()
                .eventType("EARNINGS").sentiment(0.5).confidence(0.7).build()));
        mvc.perform(post("/api/ai/extract?articleId=" + id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("OK"))
            .andExpect(jsonPath("$.extracted.eventType").value("EARNINGS"));
    }
}
