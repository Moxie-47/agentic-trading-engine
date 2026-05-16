package com.agentic.trading.intelligence.relevance;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NoiseFilter {

    private static final List<String> NOISE = List.of(
        "top 10", "you won't believe", "click here", "viral",
        "trending now", "shocking", "celebrities", "gossip",
        "astrology", "prediction 2030", "lottery", "bitcoin millionaire",
        "forex robot", "guaranteed returns"
    );

    private static final List<String> FINANCIAL = List.of(
        "nse", "bse", "sensex", "nifty", "rbi", "sebi",
        "stock", "shares", "quarterly results", "earnings",
        "revenue", "profit", "market cap", "ipo", "fii", "dii"
    );

    public boolean isNoise(String title) {
        if (title == null || title.isEmpty()) return true;
        String lower = title.toLowerCase();
        for (String n : NOISE) if (lower.contains(n)) return true;
        return false;
    }

    public boolean isFinanciallyRelevant(String content) {
        if (content == null) return false;
        String lower = content.toLowerCase();
        return FINANCIAL.stream().anyMatch(lower::contains);
    }
}
