package com.agentic.trading.kite.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Data
@ConfigurationProperties(prefix = "kite")
public class KiteProperties {
    private String apiKey = "";
    private String apiSecret = "";
    private String accessToken = "";
    private String wsUrl = "wss://ws.kite.trade";
    private boolean enabled = false;
}
