package com.agentic.trading.eventsourcing.stream;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/**
 * Pure unit test for CognitiveEventStreamConsumer.addListener — verifies it
 * registers callbacks. We don't boot Redis here. The full integration is
 * exercised in CognitiveEventPublisherIT.
 */
class CognitiveEventStreamConsumerUnitTest {

    @Test
    void addListener_appendsToListenersList() {
        CognitiveEventStreamConsumer c = new CognitiveEventStreamConsumer(
            mock(RedisConnectionFactory.class),
            mock(StringRedisTemplate.class),
            new ObjectMapper());

        c.addListener(rec -> {});
        c.addListener(rec -> {});

        @SuppressWarnings("unchecked")
        List<java.util.function.Consumer<MapRecord<String, String, String>>> listeners =
            (List<java.util.function.Consumer<MapRecord<String, String, String>>>)
                ReflectionTestUtils.getField(c, "listeners");
        assertThat(listeners).hasSize(2);
    }

    @Test
    void dispatch_invokesAllRegisteredListenersAndIsolatesErrors() throws Exception {
        CognitiveEventStreamConsumer c = new CognitiveEventStreamConsumer(
            mock(RedisConnectionFactory.class),
            mock(StringRedisTemplate.class),
            new ObjectMapper());

        AtomicInteger ok1 = new AtomicInteger();
        AtomicInteger ok2 = new AtomicInteger();
        c.addListener(rec -> ok1.incrementAndGet());
        c.addListener(rec -> { throw new RuntimeException("boom"); });
        c.addListener(rec -> ok2.incrementAndGet());

        // Reflectively invoke the private dispatch(record) method.
        var method = CognitiveEventStreamConsumer.class.getDeclaredMethod("dispatch", MapRecord.class);
        method.setAccessible(true);
        method.invoke(c, (MapRecord<String, String, String>) null);

        // Each listener got a chance — the failing one is swallowed.
        assertThat(ok1.get()).isEqualTo(1);
        assertThat(ok2.get()).isEqualTo(1);
    }
}
