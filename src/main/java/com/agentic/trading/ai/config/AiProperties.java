package com.agentic.trading.ai.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "trading.ai")
public class AiProperties {
    private boolean enabled = false;
    private String ollamaUrl = "http://localhost:11434";
    private String modelName = "qwen2.5:7b";
    private double temperature = 0.1;
    private int timeoutSeconds = 30;
}
