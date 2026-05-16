package com.agentic.trading.search.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class SearXNGResult {
    private String url;
    private String title;
    private String content;
    private String engine;
    private Double score;
    private String publishedDate;
    private String category;
}
