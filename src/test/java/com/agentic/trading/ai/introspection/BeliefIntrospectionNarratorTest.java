package com.agentic.trading.ai.introspection;

import com.agentic.trading.ai.config.AiProperties;
import com.agentic.trading.beliefs.entity.BeliefMutationLog;
import dev.langchain4j.model.chat.ChatLanguageModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.beans.factory.ObjectProvider;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

class BeliefIntrospectionNarratorTest {

    private AiProperties props;
    private ChatLanguageModel model;
    @SuppressWarnings("unchecked")
    private ObjectProvider<ChatLanguageModel> provider = Mockito.mock(ObjectProvider.class);
    private BeliefIntrospectionNarrator narrator;

    @BeforeEach
    void setUp() {
        props = new AiProperties();
        model = Mockito.mock(ChatLanguageModel.class);
        @SuppressWarnings("unchecked")
        ObjectProvider<ChatLanguageModel> p = Mockito.mock(ObjectProvider.class);
        provider = p;
        narrator = new BeliefIntrospectionNarrator(props, provider);
    }

    private BeliefMutationLog mut(String src, double oldV, double newV) {
        return BeliefMutationLog.builder()
            .id(java.util.UUID.randomUUID()).createdAt(Instant.now())
            .beliefType("TICKER").beliefKey("ABC").fieldMutated("bullish_confidence")
            .oldValue(oldV).newValue(newV).mutationDelta(newV - oldV)
            .mutationSource(src).reasoning("because")
            .build();
    }

    @Test
    void narrate_fallsBackToRuleBased_whenAiDisabled() {
        props.setEnabled(false);
        String out = narrator.narrate("ABC", 0.72, List.of(mut("agentA", 0.6, 0.72)));
        assertThat(out)
            .contains("bullish")
            .contains("ABC")
            .contains("agentA")
            .contains("1 mutations");
    }

    @Test
    void narrate_fallsBackWhenModelUnavailable() {
        props.setEnabled(true);
        when(provider.getIfAvailable()).thenReturn(null);
        String out = narrator.narrate("ABC", 0.3, List.of(mut("agentB", 0.4, 0.3)));
        assertThat(out).contains("bearish").contains("ABC");
    }

    @Test
    void narrate_neutralStringForMidConfidence() {
        props.setEnabled(false);
        String out = narrator.narrate("XYZ", 0.5, List.of());
        assertThat(out).contains("neutral").contains("no recent signals");
    }

    @Test
    void narrate_returnsLLMOutputWhenAvailable() {
        props.setEnabled(true);
        when(provider.getIfAvailable()).thenReturn(model);
        when(model.generate(anyString())).thenReturn("Strong earnings beat reported; sector momentum positive.");
        String out = narrator.narrate("ABC", 0.8, List.of(mut("agentX", 0.6, 0.8)));
        assertThat(out).contains("Strong earnings");
    }

    @Test
    void narrate_fallsBackOnLLMException() {
        props.setEnabled(true);
        when(provider.getIfAvailable()).thenReturn(model);
        when(model.generate(anyString())).thenThrow(new RuntimeException("503"));
        String out = narrator.narrate("ABC", 0.8, List.of(mut("agentX", 0.6, 0.8)));
        assertThat(out).contains("bullish").contains("ABC");
    }
}
