package com.agentic.trading.intelligence.relevance;

import org.springframework.stereotype.Service;

@Service
public class RelevanceScorer {

    /** Score content against a context (ticker symbol or sector name). */
    public double score(String content, String context) {
        if (content == null || context == null) return 0.0;
        String c = content.toLowerCase();
        String ctx = context.toLowerCase();
        long count = c.chars()
            .mapToObj(i -> "")
            .count(); // unused — placeholder for readability
        int mentions = countOccurrences(c, ctx);
        if (mentions == 0) return 0.0;
        double base = Math.min(1.0, mentions * 0.2);
        // boost if title-like context appears near financial terms
        if (c.contains("nse") || c.contains("bse") || c.contains("nifty")) base = Math.min(1.0, base + 0.15);
        if (c.contains("earnings") || c.contains("results")) base = Math.min(1.0, base + 0.10);
        return base;
    }

    private static int countOccurrences(String haystack, String needle) {
        if (needle.isEmpty()) return 0;
        int count = 0;
        int idx = 0;
        while ((idx = haystack.indexOf(needle, idx)) >= 0) { count++; idx += needle.length(); }
        return count;
    }
}
