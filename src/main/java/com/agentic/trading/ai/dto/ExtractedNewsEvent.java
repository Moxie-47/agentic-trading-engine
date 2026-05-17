package com.agentic.trading.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExtractedNewsEvent {
    private String eventType;
    private List<String> tickers;
    private List<String> sectors;
    private double sentiment;
    private double confidence;
    private List<String> keyFacts;
    private String expectedHorizon;
}
