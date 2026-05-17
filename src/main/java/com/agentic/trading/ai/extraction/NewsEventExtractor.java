package com.agentic.trading.ai.extraction;

import com.agentic.trading.ai.config.AiProperties;
import com.agentic.trading.ai.dto.ExtractedNewsEvent;
import com.agentic.trading.util.TokenBucketRateLimiter;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.model.chat.ChatLanguageModel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;

/**
 * Calls Ollama to extract structured event data from news text. Guarded by
 * trading.ai.enabled (false by default) so Ollama is never invoked unless
 * the operator explicitly turns it on.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NewsEventExtractor {

    private final AiProperties props;
    private final ObjectMapper objectMapper;
    private final ObjectProvider<ChatLanguageModel> chatModelProvider;

    private final TokenBucketRateLimiter rateLimiter =
        new TokenBucketRateLimiter(10, Duration.ofMinutes(1));

    public Optional<ExtractedNewsEvent> extract(String title, String content) {
        if (!props.isEnabled()) return Optional.empty();
        if (!rateLimiter.tryAcquire()) {
            log.debug("[AI] rate limit, skip extraction");
            return Optional.empty();
        }
        ChatLanguageModel model = chatModelProvider.getIfAvailable();
        if (model == null) {
            log.warn("[AI] ChatLanguageModel unavailable");
            return Optional.empty();
        }
        String prompt = """
            You are a financial market analyst. Extract structured information from this news article.
            Return ONLY valid JSON, no explanation, no markdown.

            Article title: %s

            Article content (first 1000 chars): %s

            Return this JSON structure:
            {
              "eventType": "EARNINGS|POLICY|REGULATORY|MACRO|COMPANY_NEWS|GLOBAL|UNKNOWN",
              "tickers": ["NSE_SYMBOL1"],
              "sectors": ["IT|BANKING|PHARMA|AUTO|FMCG|ENERGY|METAL|REALTY|INFRA"],
              "sentiment": -1.0,
              "confidence": 0.0,
              "keyFacts": ["fact1"],
              "expectedHorizon": "1h|4h|1d|1w"
            }
            """.formatted(title == null ? "" : title,
                          content == null ? "" : content.substring(0, Math.min(1000, content.length())));
        try {
            String response = model.generate(prompt);
            String clean = response.replaceAll("```json", "").replaceAll("```", "").trim();
            return Optional.of(objectMapper.readValue(clean, ExtractedNewsEvent.class));
        } catch (Exception e) {
            log.warn("[AI] extraction failed: {}", e.getMessage());
            return Optional.empty();
        }
    }
}
