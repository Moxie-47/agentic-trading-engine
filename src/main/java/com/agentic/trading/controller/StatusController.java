package com.agentic.trading.controller;

import com.agentic.trading.constant.ApiPaths;
import com.agentic.trading.kite.config.KiteProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

@RestController
@RequestMapping(ApiPaths.STATUS)
@RequiredArgsConstructor
public class StatusController {

    private final KiteProperties kiteProperties;

    @GetMapping
    public Map<String, Object> status() {
        return Map.of(
            "app", "agentic-trading",
            "phase", 1,
            "kiteEnabled", kiteProperties.isEnabled(),
            "kiteConfigured", !kiteProperties.getApiKey().isBlank()
                && !kiteProperties.getAccessToken().isBlank(),
            "timestamp", Instant.now().toString()
        );
    }
}
