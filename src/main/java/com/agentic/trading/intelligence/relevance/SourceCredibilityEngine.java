package com.agentic.trading.intelligence.relevance;

import com.agentic.trading.intelligence.entity.SourceCredibility;
import com.agentic.trading.intelligence.repository.SourceCredibilityRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Maintains per-domain credibility, used to filter and rank search results.
 * Seeded from source_credibility table on startup; updates EMA-style toward
 * 0.9 (useful) or 0.3 (noise).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SourceCredibilityEngine {

    private final SourceCredibilityRepository repository;

    private final Map<String, Double> cache = new ConcurrentHashMap<>();

    @PostConstruct
    public void warm() {
        try {
            for (SourceCredibility s : repository.findAll()) {
                cache.put(s.getDomainName(), s.getCredibilityScore());
            }
            log.info("[CRED] loaded {} source credibility entries", cache.size());
        } catch (Exception e) {
            log.warn("[CRED] warm failed: {}", e.getMessage());
        }
    }

    public double score(String url) {
        String host = host(url);
        if (host == null) return 0.5;
        return cache.getOrDefault(host, 0.5);
    }

    public void recordOutcome(String url, boolean useful) {
        String host = host(url);
        if (host == null) return;
        SourceCredibility row = repository.findById(host).orElseGet(() -> {
            SourceCredibility n = SourceCredibility.builder()
                .domainName(host)
                .credibilityScore(0.5)
                .financialRelevance(0.5)
                .noiseRate(0.5)
                .searchesReferenced(0)
                .usefulResults(0)
                .build();
            return n;
        });
        double target = useful ? 0.90 : 0.30;
        double current = row.getCredibilityScore() == null ? 0.5 : row.getCredibilityScore();
        double updated = current + (target - current) * 0.05;
        row.setCredibilityScore(Math.max(0.05, Math.min(0.99, updated)));
        row.setSearchesReferenced((row.getSearchesReferenced() == null ? 0 : row.getSearchesReferenced()) + 1);
        if (useful) {
            row.setUsefulResults((row.getUsefulResults() == null ? 0 : row.getUsefulResults()) + 1);
        }
        row.setUpdatedAt(Instant.now());
        repository.save(row);
        cache.put(host, row.getCredibilityScore());
    }

    private String host(String url) {
        try { return URI.create(url).getHost(); } catch (Exception e) { return null; }
    }
}
