package com.agentic.trading.search.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;

import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class SearXNGResponse {
    private String query;
    private Integer numberOfResults;
    private List<SearXNGResult> results;
    private List<String> suggestions;
}
