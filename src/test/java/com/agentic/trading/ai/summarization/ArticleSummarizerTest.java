package com.agentic.trading.ai.summarization;

import com.agentic.trading.ai.config.AiProperties;
import dev.langchain4j.model.chat.ChatLanguageModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.ObjectProvider;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ArticleSummarizerTest {

    private AiProperties props;
    private ChatLanguageModel model;
    @SuppressWarnings("unchecked")
    private ObjectProvider<ChatLanguageModel> provider = Mockito.mock(ObjectProvider.class);
    private ArticleSummarizer summarizer;

    @BeforeEach
    void setUp() {
        props = new AiProperties();
        model = Mockito.mock(ChatLanguageModel.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<ChatLanguageModel> p = Mockito.mock(ObjectProvider.class);
        provider = p;
        summarizer = new ArticleSummarizer(props, provider);
    }

    @Test
    void summarize_returnsEmpty_whenAiDisabled() {
        props.setEnabled(false);
        assertThat(summarizer.summarize("anything")).isEmpty();
        verify(provider, never()).getIfAvailable();
    }

    @Test
    void summarize_returnsEmpty_whenContentNull() {
        props.setEnabled(true);
        assertThat(summarizer.summarize(null)).isEmpty();
        verify(provider, never()).getIfAvailable();
    }

    @Test
    void summarize_returnsEmpty_whenModelUnavailable() {
        props.setEnabled(true);
        when(provider.getIfAvailable()).thenReturn(null);
        assertThat(summarizer.summarize("article body")).isEmpty();
    }

    @Test
    void summarize_returnsModelOutput() {
        props.setEnabled(true);
        when(provider.getIfAvailable()).thenReturn(model);
        when(model.generate(anyString())).thenReturn("This is the summary.");
        Optional<String> out = summarizer.summarize("some article content");
        assertThat(out).contains("This is the summary.");
    }

    @Test
    void summarize_returnsEmpty_whenModelThrows() {
        props.setEnabled(true);
        when(provider.getIfAvailable()).thenReturn(model);
        when(model.generate(anyString())).thenThrow(new RuntimeException("LM unavailable"));
        assertThat(summarizer.summarize("content")).isEmpty();
    }

    @Test
    void summarize_truncatesLongContentTo3000Chars() {
        props.setEnabled(true);
        when(provider.getIfAvailable()).thenReturn(model);
        when(model.generate(anyString())).thenReturn("ok");
        String huge = "x".repeat(10_000);
        summarizer.summarize(huge);
        org.mockito.ArgumentCaptor<String> cap = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(model).generate(cap.capture());
        // prompt header ~ 75 chars + 3000 truncated body
        assertThat(cap.getValue().length()).isLessThan(4_000);
    }
}
