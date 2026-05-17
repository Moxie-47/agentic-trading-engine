package com.agentic.trading.ai.contradiction;

import com.agentic.trading.ai.config.AiProperties;
import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import dev.langchain4j.model.chat.ChatLanguageModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.ObjectProvider;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

class AiContradictionFinderTest {

    private AiProperties props;
    private ChatLanguageModel model;
    @SuppressWarnings("unchecked")
    private ObjectProvider<ChatLanguageModel> provider = Mockito.mock(ObjectProvider.class);
    private AiContradictionFinder finder;

    @BeforeEach
    void setUp() {
        props = new AiProperties();
        model = Mockito.mock(ChatLanguageModel.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<ChatLanguageModel> p = Mockito.mock(ObjectProvider.class);
        provider = p;
        finder = new AiContradictionFinder(props, provider);
    }

    private TradeHypothesis h() {
        return TradeHypothesis.builder()
            .symbol("RELIANCE").direction("LONG").confidence(0.8)
            .contradictionScore(0.1).build();
    }

    @Test
    void findContradictions_emptyWhenAiDisabled() {
        props.setEnabled(false);
        assertThat(finder.findContradictions(h(), "ctx")).isEmpty();
    }

    @Test
    void findContradictions_emptyWhenModelUnavailable() {
        props.setEnabled(true);
        when(provider.getIfAvailable()).thenReturn(null);
        assertThat(finder.findContradictions(h(), "ctx")).isEmpty();
    }

    @Test
    void findContradictions_returnsModelOutput() {
        props.setEnabled(true);
        when(provider.getIfAvailable()).thenReturn(model);
        when(model.generate(anyString())).thenReturn("1. Q4 miss\n2. Sector outflow\n3. Macro headwinds");
        Optional<String> out = finder.findContradictions(h(), "price fell 2%");
        assertThat(out).isPresent();
        assertThat(out.get()).contains("Q4 miss");
    }

    @Test
    void findContradictions_emptyOnException() {
        props.setEnabled(true);
        when(provider.getIfAvailable()).thenReturn(model);
        when(model.generate(anyString())).thenThrow(new RuntimeException("502"));
        assertThat(finder.findContradictions(h(), "ctx")).isEmpty();
    }

    @Test
    void findContradictions_handlesNullConfidenceAndContext() {
        props.setEnabled(true);
        when(provider.getIfAvailable()).thenReturn(model);
        when(model.generate(anyString())).thenReturn("ok");
        TradeHypothesis h = TradeHypothesis.builder()
            .symbol("X").direction("LONG").confidence(null).contradictionScore(null).build();
        assertThat(finder.findContradictions(h, null)).contains("ok");
    }
}
