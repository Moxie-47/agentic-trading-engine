package com.agentic.trading.service;

import com.agentic.trading.constant.StreamNames;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.connection.stream.StreamReadOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;

/**
 * Ensures required Redis streams exist on startup by adding a placeholder
 * record (Redis auto-creates streams on first XADD). Idempotent; no-op if
 * streams already have data.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class StreamInitializer {

    private final StringRedisTemplate redisTemplate;

    @PostConstruct
    public void init() {
        ensureStream(StreamNames.COGNITIVE_EVENTS);
        ensureStream(StreamNames.MARKET_TICKS);
        ensureStream(StreamNames.CANDLES);
        ensureStream(StreamNames.NEWS);
    }

    private void ensureStream(String stream) {
        try {
            Long len = redisTemplate.opsForStream().size(stream);
            if (len == null || len == 0) {
                redisTemplate.opsForStream().add(stream,
                    Map.of("type", "bootstrap", "ts", String.valueOf(System.currentTimeMillis())));
                log.debug("[REDIS] initialized stream {}", stream);
            }
        } catch (Exception e) {
            log.warn("[REDIS] failed to initialize stream {}: {}", stream, e.getMessage());
        }
    }
}
