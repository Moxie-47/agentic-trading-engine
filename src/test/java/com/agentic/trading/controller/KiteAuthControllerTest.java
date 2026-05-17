package com.agentic.trading.controller;

import com.agentic.trading.kite.KiteSessionManager;
import com.agentic.trading.kite.config.KiteProperties;
import com.agentic.trading.kite.entity.KiteSession;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zerodhatech.kiteconnect.kitehttp.exceptions.KiteException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.io.IOException;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * MVC slice for the Kite OAuth controller. Important regression: exchange()
 * must NOT return access_token in the response body — only session metadata.
 */
@WebMvcTest(controllers = com.agentic.trading.controller.KiteAuthController.class)
@Import({com.agentic.trading.exception.GlobalExceptionHandler.class})
class KiteAuthControllerTest {

    @Autowired private MockMvc mvc;
    @Autowired private ObjectMapper json;

    @MockBean private KiteSessionManager sessionManager;
    @MockBean private KiteProperties props;

    @BeforeEach
    void resetProps() {
        // Default to "configured" so most tests work; individual tests override.
        when(props.getApiKey()).thenReturn("api-key-123");
        when(props.getApiSecret()).thenReturn("api-secret-456");
        when(props.isEnabled()).thenReturn(true);
    }

    @Test
    void loginUrl_returnsConfiguredFalseWhenApiKeyBlank() throws Exception {
        when(props.getApiKey()).thenReturn("");

        mvc.perform(get("/api/kite/auth/login-url"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.configured").value(false));
    }

    @Test
    void loginUrl_returnsKiteLoginUrlWhenConfigured() throws Exception {
        mvc.perform(get("/api/kite/auth/login-url"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.configured").value(true))
            .andExpect(jsonPath("$.loginUrl")
                .value(org.hamcrest.Matchers.containsString("api_key=api-key-123")))
            .andExpect(jsonPath("$.loginUrl")
                .value(org.hamcrest.Matchers.startsWith("https://kite.zerodha.com/connect/login")));
    }

    @Test
    void status_reflectsNoActiveSession() throws Exception {
        when(sessionManager.activeSession()).thenReturn(Optional.empty());

        mvc.perform(get("/api/kite/auth/status"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.hasActiveSession").value(false))
            .andExpect(jsonPath("$.apiKeyConfigured").value(true))
            .andExpect(jsonPath("$.apiSecretConfigured").value(true))
            .andExpect(jsonPath("$.kiteEnabled").value(true));
    }

    @Test
    void status_reflectsActiveSession() throws Exception {
        KiteSession s = KiteSession.builder()
            .id(42L).userId("U1").apiKey("api-key-123")
            .accessToken("SHOULD_NOT_LEAK")
            .issuedAt(Instant.parse("2026-05-17T00:00:00Z"))
            .isActive(true).build();
        when(sessionManager.activeSession()).thenReturn(Optional.of(s));

        mvc.perform(get("/api/kite/auth/status"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.hasActiveSession").value(true))
            .andExpect(jsonPath("$.sessionId").value(42))
            .andExpect(jsonPath("$.userId").value("U1"))
            .andExpect(jsonPath("$.issuedAt").value("2026-05-17T00:00:00Z"))
            // regression: the controller's status payload never leaks the access token
            .andExpect(jsonPath("$.accessToken").doesNotExist());
    }

    @Test
    void exchange_400_onBlankRequestToken() throws Exception {
        String body = json.writeValueAsString(Map.of("requestToken", ""));

        mvc.perform(post("/api/kite/auth/exchange")
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("requestToken")));
    }

    @Test
    void exchange_400_onMissingRequestTokenField() throws Exception {
        // body has unrelated field, requestToken absent -> null -> 400
        String body = "{}";

        mvc.perform(post("/api/kite/auth/exchange")
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("requestToken")));
    }

    @Test
    void exchange_200_doesNotIncludeAccessToken() throws Throwable {
        KiteSession s = KiteSession.builder()
            .id(7L).userId("U2").apiKey("api-key-123")
            .accessToken("REGRESSION_should_not_leak")
            .publicToken("PUB")
            .issuedAt(Instant.parse("2026-05-17T01:00:00Z"))
            .isActive(true).build();
        when(sessionManager.exchangeRequestToken(anyString())).thenReturn(s);
        String body = json.writeValueAsString(Map.of("requestToken", "req-tok"));

        mvc.perform(post("/api/kite/auth/exchange")
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.sessionId").value(7))
            .andExpect(jsonPath("$.userId").value("U2"))
            .andExpect(jsonPath("$.active").value(true))
            .andExpect(jsonPath("$.issuedAt").value("2026-05-17T01:00:00Z"))
            .andExpect(jsonPath("$.accessToken").doesNotExist())
            .andExpect(jsonPath("$.publicToken").doesNotExist())
            .andExpect(jsonPath("$.refreshToken").doesNotExist());
    }

    @Test
    void exchange_400_onIllegalArgumentFromManager() throws Throwable {
        when(sessionManager.exchangeRequestToken(anyString()))
            .thenThrow(new IllegalArgumentException("requestToken is required"));
        String body = json.writeValueAsString(Map.of("requestToken", "  "));
        // Branch: controller rejects blank before calling manager — assert that path.
        mvc.perform(post("/api/kite/auth/exchange")
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isBadRequest());
    }

    @Test
    void exchange_400_onIllegalStateFromManager() throws Throwable {
        when(sessionManager.exchangeRequestToken(anyString()))
            .thenThrow(new IllegalStateException("kite.api-key not configured"));
        String body = json.writeValueAsString(Map.of("requestToken", "req-tok"));

        mvc.perform(post("/api/kite/auth/exchange")
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("api-key")));
    }

    @Test
    void exchange_401_onKiteException() throws Throwable {
        when(sessionManager.exchangeRequestToken(anyString()))
            .thenThrow(new KiteException("rejected", 403));
        String body = json.writeValueAsString(Map.of("requestToken", "bad-token"));

        mvc.perform(post("/api/kite/auth/exchange")
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("Kite")));
    }

    @Test
    void exchange_502_onIOException() throws Throwable {
        when(sessionManager.exchangeRequestToken(anyString()))
            .thenThrow(new IOException("connection refused"));
        String body = json.writeValueAsString(Map.of("requestToken", "x"));

        mvc.perform(post("/api/kite/auth/exchange")
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isBadGateway())
            .andExpect(jsonPath("$.error").value(org.hamcrest.Matchers.containsString("Network")));
    }
}
