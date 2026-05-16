package com.agentic.trading.kite;

import com.agentic.trading.kite.config.KiteProperties;
import com.agentic.trading.kite.entity.KiteSession;
import com.agentic.trading.kite.repository.KiteSessionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Optional;

/**
 * Manages the active Kite Connect access token used by the websocket client.
 * Token is read from {@link KiteProperties} on startup and persisted in the
 * kite_sessions table. The daily refresh ritual (login → request_token →
 * access_token) is performed manually by the operator; this service simply
 * tracks the latest valid session.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class KiteSessionManager {

    private final KiteProperties props;
    private final KiteSessionRepository repository;

    /**
     * Persist the configured token as an active session if one doesn't already
     * exist for it. Idempotent.
     */
    public Optional<KiteSession> bootstrap() {
        if (props.getApiKey() == null || props.getApiKey().isBlank()
            || props.getAccessToken() == null || props.getAccessToken().isBlank()) {
            log.warn("[KITE] api-key or access-token not configured; session not bootstrapped");
            return Optional.empty();
        }
        return repository.findFirstByIsActiveTrueOrderByIssuedAtDesc()
            .filter(s -> s.getAccessToken().equals(props.getAccessToken()))
            .or(() -> {
                KiteSession s = KiteSession.builder()
                    .apiKey(props.getApiKey())
                    .accessToken(props.getAccessToken())
                    .issuedAt(Instant.now())
                    .isActive(true)
                    .build();
                return Optional.of(repository.save(s));
            });
    }

    public Optional<KiteSession> activeSession() {
        return repository.findFirstByIsActiveTrueOrderByIssuedAtDesc();
    }
}
