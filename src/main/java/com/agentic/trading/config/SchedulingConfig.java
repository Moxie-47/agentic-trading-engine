package com.agentic.trading.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Enables @Scheduled tasks only when {@code trading.scheduling.enabled=true} (default).
 * Tests set {@code trading.scheduling.enabled=false} to prevent background tasks
 * from racing with TRUNCATE-based cleanup in @BeforeEach.
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "trading.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class SchedulingConfig {
}
