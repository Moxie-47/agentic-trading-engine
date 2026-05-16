package com.agentic.trading.eventsourcing.stream;

import com.agentic.trading.constant.StreamNames;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.stream.Consumer;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.connection.stream.StreamOffset;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.stream.StreamMessageListenerContainer;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.function.Consumer.*;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Generic Redis Stream consumer for the cognitive-events stream. Other
 * components (Phase 4 propagation listener, Phase 6 agent router) register
 * themselves here via {@link #addListener}. This avoids spinning up a
 * separate XREAD loop per consumer.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CognitiveEventStreamConsumer {

    private final RedisConnectionFactory connectionFactory;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    private StreamMessageListenerContainer<String, MapRecord<String, String, String>> container;

    private final List<java.util.function.Consumer<MapRecord<String, String, String>>> listeners =
        new CopyOnWriteArrayList<>();

    public void addListener(java.util.function.Consumer<MapRecord<String, String, String>> l) {
        listeners.add(l);
    }

    @PostConstruct
    public void start() {
        try {
            ensureConsumerGroup();
            StreamMessageListenerContainer.StreamMessageListenerContainerOptions<String, MapRecord<String, String, String>> opts =
                StreamMessageListenerContainer.StreamMessageListenerContainerOptions.builder()
                    .pollTimeout(Duration.ofMillis(500))
                    .build();
            container = StreamMessageListenerContainer.create(connectionFactory, opts);

            container.receive(
                Consumer.from("ces-group", "ces-consumer-1"),
                StreamOffset.create(StreamNames.COGNITIVE_EVENTS, ReadOffset.lastConsumed()),
                this::dispatch
            );
            container.start();
            log.info("[STREAM] cognitive-events consumer started");
        } catch (Exception e) {
            log.warn("[STREAM] failed to start cognitive-events consumer: {}", e.getMessage());
        }
    }

    private void ensureConsumerGroup() {
        try {
            redisTemplate.opsForStream().createGroup(StreamNames.COGNITIVE_EVENTS, ReadOffset.from("0"), "ces-group");
        } catch (Exception ignore) {
            // BUSYGROUP — group already exists, fine.
        }
    }

    private void dispatch(MapRecord<String, String, String> record) {
        for (java.util.function.Consumer<MapRecord<String, String, String>> l : listeners) {
            try {
                l.accept(record);
            } catch (Exception e) {
                log.error("[STREAM] listener error: {}", e.getMessage());
            }
        }
    }

    @PreDestroy
    public void stop() {
        if (container != null) {
            container.stop();
            log.info("[STREAM] cognitive-events consumer stopped");
        }
    }
}
