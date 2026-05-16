package com.agentic.trading.news.service;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class NewsRelevanceService {

    public double compute(List<String> tickers, List<String> sectors, String title, String content) {
        double score = 0.0;
        if (tickers != null && !tickers.isEmpty()) score += 0.5;
        if (sectors != null && !sectors.isEmpty()) score += 0.3;
        if (tickers != null && tickers.size() > 2) score += 0.2;
        if (title != null && (title.toLowerCase().contains("nifty") || title.toLowerCase().contains("sensex"))) score += 0.1;
        return Math.min(1.0, score);
    }
}
