package com.agentic.trading.ai.extraction;

import com.agentic.trading.ai.config.AiProperties;
import dev.langchain4j.model.chat.ChatLanguageModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.ObjectProvider;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

class CausalRelationshipExtractorTest {

    private AiProperties props;
    private ChatLanguageModel model;
    @SuppressWarnings("unchecked")
    private ObjectProvider<ChatLanguageModel> provider = Mockito.mock(ObjectProvider.class);
    private CausalRelationshipExtractor extractor;

    @BeforeEach
    void setUp() {
        props = new AiProperties();
        model = Mockito.mock(ChatLanguageModel.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<ChatLanguageModel> p = Mockito.mock(ObjectProvider.class);
        provider = p;
        extractor = new CausalRelationshipExtractor(props, provider);
    }

    @Test
    void extractCausalChain_emptyWhenAiDisabled() {
        props.setEnabled(false);
        assertThat(extractor.extractCausalChain("X", List.of("a", "b"))).isEmpty();
    }

    @Test
    void extractCausalChain_emptyWhenModelUnavailable() {
        props.setEnabled(true);
        when(provider.getIfAvailable()).thenReturn(null);
        assertThat(extractor.extractCausalChain("X", List.of("a"))).isEmpty();
    }

    @Test
    void extractCausalChain_returnsModelText() {
        props.setEnabled(true);
        when(provider.getIfAvailable()).thenReturn(model);
        when(model.generate(anyString())).thenReturn("higher rates -> lower mortgages -> bank earnings down");
        Optional<String> out = extractor.extractCausalChain("BANK", List.of("snippet1", "snippet2"));
        assertThat(out).isPresent();
        assertThat(out.get()).contains("bank earnings down");
    }

    @Test
    void extractCausalChain_emptyOnException() {
        props.setEnabled(true);
        when(provider.getIfAvailable()).thenReturn(model);
        when(model.generate(anyString())).thenThrow(new RuntimeException("boom"));
        assertThat(extractor.extractCausalChain("BANK", List.of("a"))).isEmpty();
    }
}
