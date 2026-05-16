package com.agentic.trading.agents.orchestration;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Per-agent cooldown registry. Prevents an agent (or a search trigger key)
 * from firing repeatedly in a tight window. In-memory; lost across restarts
 * which is acceptable — cooldowns are short-lived.
 */
@Service
@Slf4j
public class AgentCooldownManager {

    private final Map<String, Instant> cooldowns = new ConcurrentHashMap<>();

    @Value("${trading.agents.cooldown-ms:30000}")
    private long defaultCooldownMs;

    public boolean isInCooldown(String key) {
        Instant until = cooldowns.get(key);
        return until != null && Instant.now().isBefore(until);
    }

    public void startCooldown(String key) { startCooldown(key, defaultCooldownMs); }

    public void startCooldown(String key, long customMs) {
        cooldowns.put(key, Instant.now().plusMillis(customMs));
    }

    public void clearCooldown(String key) { cooldowns.remove(key); }

    @Scheduled(fixedRate = 60_000)
    public void cleanup() {
        Instant now = Instant.now();
        cooldowns.entrySet().removeIf(e -> now.isAfter(e.getValue()));
    }
}
