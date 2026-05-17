package com.agentic.trading.kite;

import com.agentic.trading.kite.config.KiteProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import java.awt.Desktop;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * On startup, if Kite is enabled and there's no active access token, prints the
 * Kite login URL, attempts to open the user's browser, and blocks startup until
 * the FE OAuth exchange completes (or a timeout expires).
 *
 * Active only when kite.oauth-blocking=true so tests and headless runs are not
 * affected.
 */
@Component
@ConditionalOnProperty(prefix = "kite", name = "oauth-blocking", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class KiteOAuthBootstrapRunner implements ApplicationRunner {

    private final KiteProperties props;
    private final KiteSessionManager sessionManager;

    @Value("${kite.oauth-timeout-seconds:300}")
    private long timeoutSeconds;

    private final CountDownLatch latch = new CountDownLatch(1);

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (!props.isEnabled()) {
            log.info("[KITE_OAUTH] kite.enabled=false; bootstrap runner skipped");
            return;
        }
        if (sessionManager.activeAccessToken().isPresent()) {
            log.info("[KITE_OAUTH] active session already present; skipping login prompt");
            return;
        }
        if (props.getApiKey() == null || props.getApiKey().isBlank()) {
            log.warn("[KITE_OAUTH] kite.api-key not configured; cannot prompt for login");
            return;
        }
        String url = "https://kite.zerodha.com/connect/login?v=3&api_key="
            + URLEncoder.encode(props.getApiKey(), StandardCharsets.UTF_8);
        log.warn("===================== KITE LOGIN REQUIRED =====================");
        log.warn("Open this URL in your browser, log in, then the redirect will");
        log.warn("call /api/kite/auth/exchange with the request_token:");
        log.warn("  {}", url);
        log.warn("Waiting up to {}s for OAuth exchange to complete...", timeoutSeconds);
        log.warn("================================================================");
        tryOpenBrowser(url);

        boolean acquired = latch.await(timeoutSeconds, TimeUnit.SECONDS);
        if (acquired) {
            log.info("[KITE_OAUTH] session acquired; bootstrap complete");
        } else {
            log.warn("[KITE_OAUTH] no session within {}s; continuing without active token", timeoutSeconds);
        }
    }

    @EventListener
    public void onSessionAcquired(KiteSessionAcquiredEvent event) {
        latch.countDown();
    }

    private void tryOpenBrowser(String url) {
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(URI.create(url));
            }
        } catch (Throwable t) {
            log.debug("[KITE_OAUTH] could not open browser: {}", t.getMessage());
        }
    }
}
