package com.agentic.trading.ai.summarization;

import com.agentic.trading.ai.config.AiProperties;
import dev.langchain4j.model.chat.ChatLanguageModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
@RequiredArgsConstructor
@Slf4j
public class ArticleSummarizer {

    private final AiProperties props;
    private final ObjectProvider<ChatLanguageModel> chatModelProvider;

    public Optional<String> summarize(String content) {
        if (!props.isEnabled() || content == null) return Optional.empty();
        ChatLanguageModel m = chatModelProvider.getIfAvailable();
        if (m == null) return Optional.empty();
        try {
            return Optional.of(m.generate(
                "Summarize this article in 2 sentences (plain text, no markdown):\n\n"
                    + content.substring(0, Math.min(3000, content.length()))));
        } catch (Exception e) {
            log.warn("[AI] summarization failed: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
