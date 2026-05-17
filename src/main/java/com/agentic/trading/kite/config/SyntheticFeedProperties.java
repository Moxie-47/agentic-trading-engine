package com.agentic.trading.kite.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@Data
@ConfigurationProperties(prefix = "trading.synthetic-feed")
public class SyntheticFeedProperties {

    private boolean enabled = true;

    private double tickIntervalMs = 1000;

    private double volatilityPerTick = 0.0015;

    private double initialPrice = 1000.0;

    private List<String> symbols = List.of();

    private List<String> indices = List.of("NIFTY50");
}
