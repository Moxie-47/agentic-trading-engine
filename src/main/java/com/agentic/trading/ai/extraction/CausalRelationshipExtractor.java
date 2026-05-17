package com.agentic.trading.ai.extraction;

import com.agentic.trading.ai.config.AiProperties;
import dev.langchain4j.model.chat.ChatLanguageModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class CausalRelationshipExtractor {

    private final AiProperties props;
    private final ObjectProvider<ChatLanguageModel> chatModelProvider;

    public Optional<String> extractCausalChain(String ticker, List<String> snippets) {
        if (!props.isEnabled()) return Optional.empty();
        ChatLanguageModel m = chatModelProvider.getIfAvailable();
        if (m == null) return Optional.empty();
        String prompt = """
            Given these snippets about %s, extract a single causal chain
            (no markdown, plain text, one sentence per arrow):

            %s
            """.formatted(ticker, String.join("\n---\n", snippets));
        try { return Optional.of(m.generate(prompt)); }
        catch (Exception e) { log.warn("[AI] causal extraction failed: {}", e.getMessage()); return Optional.empty(); }
    }
}
