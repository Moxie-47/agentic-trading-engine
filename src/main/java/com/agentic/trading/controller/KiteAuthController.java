package com.agentic.trading.controller;

import com.agentic.trading.constant.ApiPaths;
import com.agentic.trading.kite.KiteSessionManager;
import com.agentic.trading.kite.config.KiteProperties;
import com.agentic.trading.kite.entity.KiteSession;
import com.zerodhatech.kiteconnect.kitehttp.exceptions.KiteException;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * REST entry points for the Kite Connect OAuth flow driven by the frontend.
 *
 * Endpoints intentionally never return the access_token — only metadata. The
 * token stays on the server, persisted in {@code kite_sessions}.
 *
 * Also serves {@code /api/kite/status} as a convenience alias so callers
 * that omit the {@code /auth} segment don't generate 404 stack traces.
 */
@RestController
@RequiredArgsConstructor
@Slf4j
public class KiteAuthController {

    private final KiteProperties props;
    private final KiteSessionManager sessionManager;

    @GetMapping(ApiPaths.KITE + "/auth/login-url")
    public Map<String, Object> loginUrl() {
        if (props.getApiKey() == null || props.getApiKey().isBlank()) {
            return Map.of(
                "configured", false,
                "message", "kite.api-key not configured"
            );
        }
        String url = "https://kite.zerodha.com/connect/login?v=3&api_key="
            + URLEncoder.encode(props.getApiKey(), StandardCharsets.UTF_8);
        return Map.of(
            "configured", true,
            "loginUrl", url
        );
    }

    @GetMapping({ApiPaths.KITE + "/auth/status", ApiPaths.KITE + "/status"})
    public Map<String, Object> status() {
        Map<String, Object> out = new HashMap<>();
        out.put("apiKeyConfigured", props.getApiKey() != null && !props.getApiKey().isBlank());
        out.put("apiSecretConfigured", props.getApiSecret() != null && !props.getApiSecret().isBlank());
        out.put("kiteEnabled", props.isEnabled());
        sessionManager.activeSession().ifPresentOrElse(
            s -> {
                out.put("hasActiveSession", true);
                out.put("sessionId", s.getId());
                out.put("userId", s.getUserId());
                out.put("issuedAt", s.getIssuedAt() != null ? s.getIssuedAt().toString() : null);
            },
            () -> out.put("hasActiveSession", false)
        );
        return out;
    }

    @PostMapping(ApiPaths.KITE + "/auth/exchange")
    public ResponseEntity<Map<String, Object>> exchange(@RequestBody ExchangeRequest req) {
        if (req == null || req.getRequestToken() == null || req.getRequestToken().isBlank()) {
            return ResponseEntity.badRequest().body(Map.of("error", "requestToken is required"));
        }
        try {
            KiteSession s = sessionManager.exchangeRequestToken(req.getRequestToken());
            return ResponseEntity.ok(Map.of(
                "sessionId", s.getId(),
                "userId", s.getUserId() == null ? "" : s.getUserId(),
                "issuedAt", s.getIssuedAt().toString(),
                "active", Boolean.TRUE.equals(s.getIsActive())
            ));
        } catch (IllegalArgumentException | IllegalStateException e) {
            log.warn("[KITE_AUTH] exchange rejected: {}", e.getMessage());
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        } catch (KiteException e) {
            log.warn("[KITE_AUTH] kite rejected request_token: code={} msg={}", e.code, e.message);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("error", "Kite rejected request_token"));
        } catch (IOException e) {
            log.error("[KITE_AUTH] network error during exchange", e);
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                .body(Map.of("error", "Network error talking to Kite"));
        }
    }

    @Data
    public static class ExchangeRequest {
        @NotBlank
        private String requestToken;
    }
}
