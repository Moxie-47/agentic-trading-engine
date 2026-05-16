package com.agentic.trading.scrape.service;

import com.agentic.trading.scrape.dto.ScrapedArticle;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Thin wrapper that lets callers swap the extraction strategy later.
 */
@Service
@RequiredArgsConstructor
public class ArticleExtractionService {

    private final HtmlScraperService scraper;

    public Optional<ScrapedArticle> extract(String url) {
        return scraper.scrape(url);
    }
}
