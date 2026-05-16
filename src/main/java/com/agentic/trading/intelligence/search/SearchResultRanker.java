package com.agentic.trading.intelligence.search;

import org.springframework.stereotype.Service;

@Service
public class SearchResultRanker {

    /**
     * Composite ranking score for a search result.
     * weights: 0.5 credibility, 0.3 relevance, 0.2 sentiment magnitude.
     */
    public double score(double credibility, double relevance, double sentiment) {
        return 0.5 * credibility + 0.3 * relevance + 0.2 * Math.abs(sentiment);
    }
}
