package com.agentic.trading.ai.orchestration;

import com.agentic.trading.ai.config.AiProperties;
import com.agentic.trading.ai.dto.ExtractedNewsEvent;
import com.agentic.trading.ai.extraction.NewsEventExtractor;
import com.agentic.trading.news.entity.NewsArticle;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;

/**
 * Coordinates which articles get sent to LLM vs handled by rule-based
 * parsing. AI calls are always async to keep belief updates off the
 * critical path.
 */
@Service
@RequiredArgsConstructor
public class AiOrchestrationService {

    private final AiProperties props;
    private final NewsEventExtractor extractor;

    @Async("virtualThreadExecutor")
    public CompletableFuture<Optional<ExtractedNewsEvent>> extractIfEligible(NewsArticle article) {
        if (!props.isEnabled()) return CompletableFuture.completedFuture(Optional.empty());
        if (article.getRelevanceScore() == null || article.getRelevanceScore() < 0.7) {
            return CompletableFuture.completedFuture(Optional.empty());
        }
        return CompletableFuture.completedFuture(
            extractor.extract(article.getTitle(), article.getContent()));
    }
}
