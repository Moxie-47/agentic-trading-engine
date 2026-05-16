package com.agentic.trading.scrape.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ScrapedArticle {
    private String url;
    private String title;
    private String body;
    private String publishedAt;
    private int wordCount;
}
