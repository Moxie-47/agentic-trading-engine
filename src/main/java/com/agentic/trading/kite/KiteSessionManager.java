package com.agentic.trading.kite;

import com.agentic.trading.kite.config.KiteProperties;
import com.agentic.trading.kite.entity.KiteSession;
import com.agentic.trading.kite.repository.KiteSessionRepository;
import com.zerodhatech.kiteconnect.KiteConnect;
import com.zerodhatech.kiteconnect.kitehttp.exceptions.KiteException;
import com.zerodhatech.models.User;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.time.Instant;
import java.util.Optional;

/**
 * Owns the Kite Connect SDK client and the active session token.
 *
 * Token resolution order on read:
 *   1. Active row in {@code kite_sessions} (FE-driven OAuth exchange).
 *   2. Env var {@code KITE_ACCESS_TOKEN} (seeded via {@link #bootstrap()}).
 *
 * The SDK client ({@link KiteConnect}) is rebuilt on each call to pick up
 * the latest token without restarts. Operations:
 *   - {@link #bootstrap()} — startup-time wiring using KITE_ACCESS_TOKEN env var.
 *   - {@link #exchangeRequestToken(String)} — OAuth exchange via FE login flow.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class KiteSessionManager {

    private final KiteProperties props;
    private final KiteSessionRepository repository;
    private final ApplicationEventPublisher eventPublisher;

    private volatile KiteConnect kiteConnect;
    private volatile String boundToken;

    /**
     * Returns the SDK client bound to the freshest available access token.
     * Empty when api-key missing or no usable token exists yet.
     */
    public synchronized Optional<KiteConnect> client() {
        if (props.getApiKey() == null || props.getApiKey().isBlank()) {
            return Optional.empty();
        }
        String token = activeAccessToken().orElse(null);
        if (token == null) {
            return Optional.empty();
        }
        if (kiteConnect == null) {
            kiteConnect = new KiteConnect(props.getApiKey());
        }
        if (props.getUserId() != null && !props.getUserId().isBlank()) {
            kiteConnect.setUserId(props.getUserId());
        }
        if (!token.equals(boundToken)) {
            kiteConnect.setAccessToken(token);
            boundToken = token;
        }
        return Optional.of(kiteConnect);
    }

    /** Active token: DB row first, env-var fallback. */
    public Optional<String> activeAccessToken() {
        return repository.findFirstByIsActiveTrueOrderByIssuedAtDesc()
            .map(KiteSession::getAccessToken)
            .filter(t -> t != null && !t.isBlank())
            .or(() -> Optional.ofNullable(props.getAccessToken())
                .filter(t -> !t.isBlank()));
    }

    /**
     * Persist the configured env-var token as an active session if no other
     * session is active. Idempotent. Only seeds from env when DB is empty so
     * an operator-issued FE token isn't overwritten by stale env on restart.
     */
    @Transactional
    public Optional<KiteSession> bootstrap() {
        Optional<KiteSession> existing = repository.findFirstByIsActiveTrueOrderByIssuedAtDesc();
        if (existing.isPresent()) {
            log.info("[KITE] using existing active session id={}", existing.get().getId());
            return existing;
        }
        if (props.getApiKey() == null || props.getApiKey().isBlank()
            || props.getAccessToken() == null || props.getAccessToken().isBlank()) {
            log.warn("[KITE] api-key or access-token not configured; session not bootstrapped");
            return Optional.empty();
        }
        KiteSession s = KiteSession.builder()
            .apiKey(props.getApiKey())
            .accessToken(props.getAccessToken())
            .userId(props.getUserId())
            .issuedAt(Instant.now())
            .isActive(true)
            .build();
        return Optional.of(repository.save(s));
    }

    /**
     * Exchange a request_token (from Kite login redirect) for an access_token.
     * Marks any prior active session inactive and persists the new one.
     */
    @Transactional
    public KiteSession exchangeRequestToken(String requestToken) throws IOException, KiteException {
        if (requestToken == null || requestToken.isBlank()) {
            throw new IllegalArgumentException("requestToken is required");
        }
        if (props.getApiKey() == null || props.getApiKey().isBlank()) {
            throw new IllegalStateException("kite.api-key not configured");
        }
        if (props.getApiSecret() == null || props.getApiSecret().isBlank()) {
            throw new IllegalStateException("kite.api-secret not configured");
        }
        KiteConnect kc = new KiteConnect(props.getApiKey());
        User user = kc.generateSession(requestToken, props.getApiSecret());

        repository.findFirstByIsActiveTrueOrderByIssuedAtDesc().ifPresent(prev -> {
            prev.setIsActive(false);
            repository.save(prev);
        });
        KiteSession s = KiteSession.builder()
            .apiKey(props.getApiKey())
            .accessToken(user.accessToken)
            .publicToken(user.publicToken)
            .userId(user.userId)
            .issuedAt(Instant.now())
            .isActive(true)
            .build();
        KiteSession saved = repository.save(s);

        // Rebind SDK client to the new token.
        synchronized (this) {
            kiteConnect = kc;
            kiteConnect.setAccessToken(user.accessToken);
            kiteConnect.setPublicToken(user.publicToken);
            boundToken = user.accessToken;
        }
        log.info("[KITE] new session issued id={} user={}", saved.getId(), saved.getUserId());
        eventPublisher.publishEvent(new KiteSessionAcquiredEvent(saved));
        return saved;
    }

    public Optional<KiteSession> activeSession() {
        return repository.findFirstByIsActiveTrueOrderByIssuedAtDesc();
    }
}
