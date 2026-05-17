package com.agentic.trading.ai.extraction;

import com.agentic.trading.ai.config.AiProperties;
import com.agentic.trading.ai.dto.ExtractedNewsEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.model.chat.ChatLanguageModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.ObjectProvider;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

class NewsEventExtractorTest {

    private AiProperties props;
    private ChatLanguageModel model;
    private NewsEventExtractor extractor;
    @SuppressWarnings("unchecked")
    private ObjectProvider<ChatLanguageModel> provider = Mockito.mock(ObjectProvider.class);

    @BeforeEach
    void setUp() {
        props = new AiProperties();
        model = Mockito.mock(ChatLanguageModel.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<ChatLanguageModel> p = Mockito.mock(ObjectProvider.class);
        provider = p;
        extractor = new NewsEventExtractor(props, new ObjectMapper(), provider);
    }

    @Test
    void extract_returnsEmpty_whenAiDisabled() {
        props.setEnabled(false);
        assertThat(extractor.extract("title", "content")).isEmpty();
    }

    @Test
    void extract_returnsEmpty_whenModelUnavailable() {
        props.setEnabled(true);
        when(provider.getIfAvailable()).thenReturn(null);
        assertThat(extractor.extract("title", "content")).isEmpty();
    }

    @Test
    void extract_parsesValidJson_intoEvent() {
        props.setEnabled(true);
        when(provider.getIfAvailable()).thenReturn(model);
        when(model.generate(anyString())).thenReturn("""
            {
              "eventType": "EARNINGS",
              "tickers": ["RELIANCE", "INFY"],
              "sectors": ["IT"],
              "sentiment": 0.6,
              "confidence": 0.8,
              "keyFacts": ["beat estimates"],
              "expectedHorizon": "1d"
            }
            """);
        Optional<ExtractedNewsEvent> out = extractor.extract("Title", "Some article body");
        assertThat(out).isPresent();
        assertThat(out.get().getEventType()).isEqualTo("EARNINGS");
        assertThat(out.get().getTickers()).containsExactly("RELIANCE", "INFY");
        assertThat(out.get().getSectors()).containsExactly("IT");
        assertThat(out.get().getSentiment()).isEqualTo(0.6);
        assertThat(out.get().getConfidence()).isEqualTo(0.8);
    }

    @Test
    void extract_stripsMarkdownFences() {
        props.setEnabled(true);
        when(provider.getIfAvailable()).thenReturn(model);
        when(model.generate(anyString())).thenReturn(
            "```json\n{\"eventType\":\"MACRO\",\"sentiment\":-0.5,\"confidence\":0.7}\n```");
        Optional<ExtractedNewsEvent> out = extractor.extract("Title", "body");
        assertThat(out).isPresent();
        assertThat(out.get().getEventType()).isEqualTo("MACRO");
        assertThat(out.get().getSentiment()).isEqualTo(-0.5);
    }

    @Test
    void extract_returnsEmpty_onMalformedJson() {
        props.setEnabled(true);
        when(provider.getIfAvailable()).thenReturn(model);
        when(model.generate(anyString())).thenReturn("definitely not json");
        assertThat(extractor.extract("title", "content")).isEmpty();
    }

    @Test
    void extract_returnsEmpty_whenModelThrows() {
        props.setEnabled(true);
        when(provider.getIfAvailable()).thenReturn(model);
        when(model.generate(anyString())).thenThrow(new RuntimeException("server down"));
        assertThat(extractor.extract("title", "content")).isEmpty();
    }

    @Test
    void extract_handlesNullTitleAndContent() {
        props.setEnabled(true);
        when(provider.getIfAvailable()).thenReturn(model);
        when(model.generate(anyString())).thenReturn(
            "{\"eventType\":\"UNKNOWN\",\"sentiment\":0.0,\"confidence\":0.0}");
        Optional<ExtractedNewsEvent> out = extractor.extract(null, null);
        assertThat(out).isPresent();
        assertThat(out.get().getEventType()).isEqualTo("UNKNOWN");
    }
}
