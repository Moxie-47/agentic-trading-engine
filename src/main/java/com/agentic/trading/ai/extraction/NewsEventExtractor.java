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
import java.util.concurrent.Semaphore;

/**
 * Calls the LLM (LM Studio / Ollama) to extract structured event data from news text.
 * Guarded by trading.ai.enabled and rate-limited to avoid overwhelming local models.
 * A semaphore ensures only 1 LLM call runs at a time (local models are single-threaded).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NewsEventExtractor {

    private final AiProperties props;
    private final ObjectMapper objectMapper;
    private final ObjectProvider<ChatLanguageModel> chatModelProvider;

    private final TokenBucketRateLimiter rateLimiter =
        new TokenBucketRateLimiter(3, Duration.ofMinutes(1));

    private final Semaphore llmSemaphore = new Semaphore(2);

    /**
     * Called by the single consumer thread in {@link LlmExtractionQueue}.
     * Blocks until a rate-limit token is available.
     */
    void acquireRateLimitSlot() {
        rateLimiter.acquire();
    }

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
        String prompt = buildPrompt(title, content);
        int queued = llmSemaphore.getQueueLength();
        if (queued > 0) {
            log.info("[AI] queued for LLM (position ~{}, available permits={})", queued + 1, llmSemaphore.availablePermits());
        }
        try {
            if (!llmSemaphore.tryAcquire(2, java.util.concurrent.TimeUnit.MINUTES)) {
                log.debug("[AI] LLM queue full after 2min wait, skip extraction");
                return Optional.empty();
            }
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        }
        log.info("[AI] LLM slot acquired, extracting: {}", title == null ? "?" : title.substring(0, Math.min(60, title.length())));
        try {
            String response = model.generate(prompt);
            String clean = response.replaceAll("```json", "").replaceAll("```", "").trim();
            return Optional.of(objectMapper.readValue(clean, ExtractedNewsEvent.class));
        } catch (Exception e) {
            log.warn("[AI] extraction failed: {}", e.getMessage());
            return Optional.empty();
        } finally {
            llmSemaphore.release();
        }
    }

    /**
     * Extract without acquiring the rate-limit token or the semaphore.
     * Called exclusively from the single-consumer thread in {@link LlmExtractionQueue},
     * which already called {@link #acquireRateLimitSlot()} and is the only caller
     * (no concurrent access, semaphore not needed).
     */
    public Optional<ExtractedNewsEvent> extractNow(String title, String content) {
        if (!props.isEnabled()) return Optional.empty();
        ChatLanguageModel model = chatModelProvider.getIfAvailable();
        if (model == null) {
            log.warn("[AI] ChatLanguageModel unavailable");
            return Optional.empty();
        }
        String prompt = buildPrompt(title, content);
        log.info("[AI] extractNow: {}", title == null ? "?" : title.substring(0, Math.min(60, title.length())));
        try {
            String response = model.generate(prompt);
            String clean = response.replaceAll("```json", "").replaceAll("```", "").trim();
            return Optional.of(objectMapper.readValue(clean, ExtractedNewsEvent.class));
        } catch (Exception e) {
            log.warn("[AI] extraction failed: {}", e.getMessage());
            return Optional.empty();
        }
    }

    private String buildPrompt(String title, String content) {
        return """
            You are a financial market analyst specializing in Indian equities.
            Extract structured information from this news article.
            Return ONLY valid JSON, no explanation, no markdown.

            CRITICAL: For tickers, always use the exact NSE trading symbol.
            Common mappings: Vodafone Idea -> IDEA, Paytm/One97 -> PAYTM,
            Oracle Financial -> OFSS, Bharti Airtel -> BHARTIARTL,
            State Bank of India -> SBIN, Hindustan Unilever -> HINDUNILVR,
            Larsen & Toubro -> LT, Mahindra & Mahindra -> M&M,
            Bajaj Auto -> BAJAJ-AUTO, Tech Mahindra -> TECHM,
            LTIMindtree -> LTIM, Tata Consumer Products -> TATACONSUM,
            Persistent Systems -> PERSISTENT, Coforge -> COFORGE,
            Mphasis -> MPHASIS, L&T Technology Services -> LTTS,
            Colgate-Palmolive India -> COLPAL, IRCON International -> IRCON.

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
    }
}
