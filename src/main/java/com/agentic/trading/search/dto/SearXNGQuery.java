package com.agentic.trading.search.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearXNGQuery {
    private String query;
    private List<String> categories;
    private String timeRange;
    private String language;
}
