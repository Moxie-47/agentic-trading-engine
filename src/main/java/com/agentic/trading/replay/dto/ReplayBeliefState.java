package com.agentic.trading.replay.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReplayBeliefState {
    private Instant timestamp;
    private double marketBullish;
    private Map<String, Double> sectorMomentum;
    private Map<String, Double> tickerBullish;
    private int mutationsApplied;
}
