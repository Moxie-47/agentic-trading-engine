package com.agentic.trading.support;

import com.agentic.trading.kite.repository.KiteSessionRepository;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

/** Live test base for Kite REST + ticker. Requires creds in env + active session in DB. */
@Tag("live")
public abstract class AbstractLiveKiteTest extends AbstractIntegrationTest {

    @Autowired
    private KiteSessionRepository sessionRepo;

    @DynamicPropertySource
    static void enableKite(DynamicPropertyRegistry r) {
        r.add("kite.enabled", () -> "true");
        r.add("kite.api-key", () -> System.getenv().getOrDefault("KITE_API_KEY", ""));
        r.add("kite.api-secret", () -> System.getenv().getOrDefault("KITE_API_SECRET", ""));
    }

    @BeforeEach
    void ensureKiteCredsAndSession() {
        Assumptions.assumeTrue(
            System.getenv("KITE_API_KEY") != null && !System.getenv("KITE_API_KEY").isBlank(),
            "KITE_API_KEY missing");
        Assumptions.assumeTrue(
            System.getenv("KITE_API_SECRET") != null && !System.getenv("KITE_API_SECRET").isBlank(),
            "KITE_API_SECRET missing");
        Assumptions.assumeTrue(
            sessionRepo.findFirstByIsActiveTrueOrderByIssuedAtDesc().isPresent(),
            "No active Kite session — run OAuth first");
    }
}
