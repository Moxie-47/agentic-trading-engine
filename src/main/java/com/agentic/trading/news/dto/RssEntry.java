package com.agentic.trading.news.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Minimal projection of a single RSS feed entry produced by {@link
 * com.agentic.trading.news.service.NewsIngestionService}.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RssEntry {
    private String sourceName;
    private String title;
    private String url;
    private String description;
    private Instant publishedAt;
}
