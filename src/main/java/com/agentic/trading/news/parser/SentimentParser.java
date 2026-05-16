package com.agentic.trading.news.parser;

import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Lexicon-based financial sentiment. Returns -1.0 (very bearish) to +1.0
 * (very bullish). No LLM. Phase 14 optionally layers LLM-derived sentiment.
 */
@Service
public class SentimentParser {

    private static final Map<String, Double> BULLISH_TERMS = Map.ofEntries(
        Map.entry("surge", 0.8),
        Map.entry("rally", 0.7),
        Map.entry("breakout", 0.7),
        Map.entry("profit", 0.5),
        Map.entry("growth", 0.5),
        Map.entry("beat expectations", 0.8),
        Map.entry("record high", 0.9),
        Map.entry("upgrade", 0.7),
        Map.entry("strong results", 0.7),
        Map.entry("dividend", 0.4),
        Map.entry("acquisition", 0.3)
    );

    private static final Map<String, Double> BEARISH_TERMS = Map.ofEntries(
        Map.entry("crash", -0.9),
        Map.entry("collapse", -0.9),
        Map.entry("sell-off", -0.8),
        Map.entry("loss", -0.5),
        Map.entry("decline", -0.5),
        Map.entry("miss expectations", -0.8),
        Map.entry("downgrade", -0.7),
        Map.entry("weak results", -0.7),
        Map.entry("investigation", -0.6),
        Map.entry("recall", -0.5),
        Map.entry("fraud", -0.9)
    );

    public double parse(String text) {
        if (text == null || text.isEmpty()) return 0.0;
        String lower = text.toLowerCase();
        double score = 0.0;
        int matches = 0;
        for (Map.Entry<String, Double> e : BULLISH_TERMS.entrySet()) {
            if (lower.contains(e.getKey())) { score += e.getValue(); matches++; }
        }
        for (Map.Entry<String, Double> e : BEARISH_TERMS.entrySet()) {
            if (lower.contains(e.getKey())) { score += e.getValue(); matches++; }
        }
        if (matches == 0) return 0.0;
        return Math.max(-1.0, Math.min(1.0, score / matches));
    }
}
