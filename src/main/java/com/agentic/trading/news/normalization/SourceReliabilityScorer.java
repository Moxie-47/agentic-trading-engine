package com.agentic.trading.news.normalization;

import com.agentic.trading.news.entity.NewsSource;
import com.agentic.trading.news.repository.NewsSourceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * Updates per-source reliability based on whether an article was found useful
 * (i.e. caused a belief mutation). Bounded EMA toward 0.95 (useful) / 0.40 (noise).
 */
@Service
@RequiredArgsConstructor
public class SourceReliabilityScorer {

    private final NewsSourceRepository repository;

    private static final double LEARN_RATE = 0.05;

    @Transactional
    public void recordOutcome(String sourceName, boolean wasUseful) {
        NewsSource src = repository.findBySourceName(sourceName).orElse(null);
        if (src == null) return;
        double current = src.getReliabilityScore() == null ? 0.5 : src.getReliabilityScore();
        double target = wasUseful ? 0.95 : 0.40;
        double updated = current + (target - current) * LEARN_RATE;
        src.setReliabilityScore(Math.max(0.05, Math.min(0.99, updated)));
        src.setArticlesIndexed((src.getArticlesIndexed() == null ? 0 : src.getArticlesIndexed()) + 1);
        src.setUpdatedAt(Instant.now());
        repository.save(src);
    }
}
