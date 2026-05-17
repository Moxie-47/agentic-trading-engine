package com.agentic.trading.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "trading.ai")
public class AiProperties {
    private boolean enabled = false;
    private String baseUrl = "http://localhost:1234/v1";
    private String modelName = "qwen3.5-9b";
    private String apiKey = "lm-studio";
    private double temperature = 0.1;
    private int timeoutSeconds = 30;
}
