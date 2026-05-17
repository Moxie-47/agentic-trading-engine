package com.agentic.trading.ai.contradiction;

import com.agentic.trading.ai.config.AiProperties;
import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import dev.langchain4j.model.chat.ChatLanguageModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class AiContradictionFinder {

    private final AiProperties props;
    private final ObjectProvider<ChatLanguageModel> chatModelProvider;

    public Optional<String> findContradictions(TradeHypothesis h, String recentPriceContext) {
        if (!props.isEnabled()) return Optional.empty();
        ChatLanguageModel m = chatModelProvider.getIfAvailable();
        if (m == null) return Optional.empty();
        String prompt = """
            Hypothesis: %s on %s with confidence %.2f.
            Recent price context: %s

            Identify up to 3 specific reasons this hypothesis might be wrong.
            Plain text, no markdown.
            """.formatted(h.getDirection(), h.getSymbol(),
                          h.getConfidence() == null ? 0 : h.getConfidence(),
                          recentPriceContext == null ? "" : recentPriceContext);
        try { return Optional.of(m.generate(prompt)); }
        catch (Exception e) { log.warn("[AI] contradiction-finder failed: {}", e.getMessage()); return Optional.empty(); }
    }
}
