package com.agentic.trading.ai.introspection;

import com.agentic.trading.ai.config.AiProperties;
import com.agentic.trading.beliefs.entity.BeliefMutationLog;
import dev.langchain4j.model.chat.ChatLanguageModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * LLM-narrated explanation of why the system holds a belief. Falls back to
 * rule-based string when AI disabled or call fails.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BeliefIntrospectionNarrator {

    private final AiProperties props;
    private final ObjectProvider<ChatLanguageModel> chatModelProvider;

    public String narrate(String symbol, double currentConfidence,
                          List<BeliefMutationLog> recent) {
        if (!props.isEnabled()) return ruleBasedNarrative(symbol, currentConfidence, recent);
        ChatLanguageModel m = chatModelProvider.getIfAvailable();
        if (m == null) return ruleBasedNarrative(symbol, currentConfidence, recent);

        String mutationSummary = recent.stream().limit(10).map(r -> String.format(
            "[%s] %s: %.3f -> %.3f (%s) by %s",
            r.getCreatedAt(), r.getFieldMutated(),
            r.getOldValue() == null ? 0 : r.getOldValue(),
            r.getNewValue() == null ? 0 : r.getNewValue(),
            r.reasoningTruncated(80),
            r.getMutationSource()
        )).collect(Collectors.joining("\n"));

        String prompt = """
            A recursive market cognition system holds the following belief about %s:
            Current bullish confidence: %.2f (0=very bearish, 1=very bullish)

            Recent belief mutations:
            %s

            In 2-3 plain-text sentences (no markdown), explain why the system holds this belief.
            Cite specific signals.
            """.formatted(symbol, currentConfidence, mutationSummary);
        try { return m.generate(prompt); }
        catch (Exception e) {
            log.warn("[AI] narrator fallback: {}", e.getMessage());
            return ruleBasedNarrative(symbol, currentConfidence, recent);
        }
    }

    private String ruleBasedNarrative(String symbol, double confidence, List<BeliefMutationLog> recent) {
        String direction = confidence > 0.6 ? "bullish" : confidence < 0.4 ? "bearish" : "neutral";
        String primarySource = recent.isEmpty() ? "no recent signals" : recent.get(0).getMutationSource();
        return String.format(
            "The system is %s on %s with %.0f%% confidence. Most recent signal: %s. Based on %d mutations.",
            direction, symbol, confidence * 100, primarySource, recent.size());
    }
}
