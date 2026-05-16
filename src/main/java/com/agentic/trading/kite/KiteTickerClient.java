package com.agentic.trading.kite;

import com.agentic.trading.kite.config.KiteProperties;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * Placeholder Kite Connect ticker client.
 *
 * Real wiring (Kite v3 JavaKiteConnect ticker) requires a valid daily access
 * token + subscribed instrument tokens. This bean starts only when
 * `kite.enabled=true` AND credentials are present, leaving local dev safe
 * to boot without Kite access.
 *
 * When integration is added, this is where the ticker would parse binary
 * frames into RawTick rows and emit tick events on the Redis stream.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class KiteTickerClient {

    private final KiteProperties props;
    private final KiteSessionManager sessionManager;

    @PostConstruct
    public void start() {
        if (!props.isEnabled()) {
            log.info("[KITE] ticker disabled (kite.enabled=false); skipping connect");
            return;
        }
        sessionManager.bootstrap().ifPresentOrElse(
            session -> log.info("[KITE] ticker would connect with session id={}", session.getId()),
            ()      -> log.warn("[KITE] ticker enabled but no usable session; check env vars")
        );
    }
}
