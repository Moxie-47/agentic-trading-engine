package com.agentic.trading.kite.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Data
@ConfigurationProperties(prefix = "kite")
public class KiteProperties {
    private String apiKey = "";
    private String apiSecret = "";
    private String accessToken = "";
    private String userId = "";
    private boolean enabled = false;
    private List<Long> instrumentTokens = new ArrayList<>();
    /** Map of instrument-token → trading symbol used when persisting raw ticks. */
    private Map<Long, String> instrumentTokenSymbols = new HashMap<>();
    /** modeFull | modeQuote | modeLtp (case-insensitive). */
    private String tickerMode = "modeFull";
    private int maxReconnectRetries = 10;
    private int maxReconnectIntervalSec = 30;
}
