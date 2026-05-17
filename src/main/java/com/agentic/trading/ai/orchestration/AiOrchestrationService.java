package com.agentic.trading.ai.orchestration;

import com.agentic.trading.ai.config.AiProperties;
import com.agentic.trading.ai.dto.ExtractedNewsEvent;
import com.agentic.trading.ai.extraction.NewsEventExtractor;
import com.agentic.trading.beliefs.service.BeliefMutationService;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.eventsourcing.publisher.CognitiveEventPublisher;
import com.agentic.trading.news.entity.NewsArticle;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Async orchestration of AI calls. All LLM invocations stay off the
 * synchronous belief-update path (README non-negotiable #4). When extraction
 * returns, the extracted event is translated into reinforcement mutations
 * on the affected tickers and sectors using the model's own confidence as
 * the reliability weight.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AiOrchestrationService {

    private final AiProperties props;
    private final NewsEventExtractor extractor;
    private final BeliefMutationService beliefMutationService;
    private final CognitiveEventPublisher eventPublisher;

    @Async("virtualThreadExecutor")
    public CompletableFuture<Optional<ExtractedNewsEvent>> extractIfEligible(NewsArticle article,
                                                                              UUID causationEventId) {
        if (!props.isEnabled()) return CompletableFuture.completedFuture(Optional.empty());
        if (article.getRelevanceScore() == null || article.getRelevanceScore() < 0.7) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        Optional<ExtractedNewsEvent> extracted =
            extractor.extract(article.getTitle(), article.getContent());
        extracted.ifPresent(ev -> {
            publishAiEvent(article, ev);
            applyExtractedEventToBeliefs(article, ev, causationEventId);
        });
        return CompletableFuture.completedFuture(extracted);
    }

    private void applyExtractedEventToBeliefs(NewsArticle article,
                                              ExtractedNewsEvent event,
                                              UUID causationEventId) {
        try {
            double aiReliability = clamp(event.getConfidence());
            double sentiment = clampSentiment(event.getSentiment());
            if (Math.abs(sentiment) < 0.05) return;

            String reasoning = String.format("AI extraction: %s sentiment=%.2f confidence=%.2f title=%s",
                event.getEventType(), sentiment, aiReliability,
                article.getTitle() == null ? "" : article.getTitle());

            List<String> tickers = event.getTickers();
            if (tickers != null) {
                for (String t : tickers) {
                    if (t == null || t.isBlank()) continue;
                    beliefMutationService.mutateTickerBullish(
                        t, sentiment * 0.15, aiReliability,
                        "AiOrchestrationService", reasoning, causationEventId);
                }
            }
            List<String> sectors = event.getSectors();
            if (sectors != null) {
                for (String s : sectors) {
                    if (s == null || s.isBlank()) continue;
                    beliefMutationService.mutateSectorMomentum(
                        s, sentiment * 0.10, aiReliability,
                        "AiOrchestrationService", reasoning, causationEventId);
                }
            }
            if ("MACRO".equalsIgnoreCase(event.getEventType())
                || "POLICY".equalsIgnoreCase(event.getEventType())) {
                beliefMutationService.mutateMarketBullish(
                    sentiment * 0.08, aiReliability,
                    "AiOrchestrationService", reasoning, causationEventId);
            }
            log.info("[AI] applied {} ticker + {} sector mutations from extraction",
                tickers == null ? 0 : tickers.size(),
                sectors == null ? 0 : sectors.size());
        } catch (Exception e) {
            log.warn("[AI] failed to apply extracted event to beliefs: {}", e.getMessage());
        }
    }

    private void publishAiEvent(NewsArticle article, ExtractedNewsEvent ev) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("title", article.getTitle() != null ? article.getTitle() : "");
            payload.put("eventType", ev.getEventType() != null ? ev.getEventType() : "");
            payload.put("sentiment", ev.getSentiment());
            payload.put("confidence", ev.getConfidence());
            payload.put("tickers", ev.getTickers() != null ? ev.getTickers() : List.of());
            payload.put("sectors", ev.getSectors() != null ? ev.getSectors() : List.of());
            payload.put("keyFacts", ev.getKeyFacts() != null ? ev.getKeyFacts() : List.of());
            payload.put("horizon", ev.getExpectedHorizon() != null ? ev.getExpectedHorizon() : "");
            payload.put("source", article.getSourceName() != null ? article.getSourceName() : "");
            eventPublisher.publish(
                CognitiveEventType.AI_EXTRACTED,
                article.getTitle() != null ? article.getTitle() : "unknown",
                "AI",
                payload,
                "AiOrchestrationService", null);
        } catch (Exception e) {
            log.debug("[AI] failed to publish extraction event: {}", e.getMessage());
        }
    }

    private double clamp(double v) {
        if (Double.isNaN(v)) return 0.5;
        return Math.max(0.0, Math.min(1.0, v));
    }

    private double clampSentiment(double v) {
        if (Double.isNaN(v)) return 0.0;
        return Math.max(-1.0, Math.min(1.0, v));
    }
}
