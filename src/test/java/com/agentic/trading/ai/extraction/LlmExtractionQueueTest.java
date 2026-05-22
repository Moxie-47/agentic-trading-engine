package com.agentic.trading.ai.extraction;

import com.agentic.trading.ai.dto.ExtractedNewsEvent;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;

class LlmExtractionQueueTest {

    /** Helper: create queue with no-op rate limiter for fast tests */
    private LlmExtractionQueue queue(int capacity) {
        return new LlmExtractionQueue(capacity, () -> {});
    }

    @Test
    void processes_all_enqueued_tasks_eventually() throws InterruptedException {
        AtomicInteger processed = new AtomicInteger();
        CountDownLatch latch = new CountDownLatch(5);
        LlmExtractionQueue q = queue(10);

        for (int i = 0; i < 5; i++) {
            boolean accepted = q.offer(() -> {
                processed.incrementAndGet();
                latch.countDown();
                return Optional.empty();
            });
            assertThat(accepted).isTrue();
        }

        assertThat(latch.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(processed.get()).isEqualTo(5);
        q.shutdown();
    }

    @Test
    void drops_when_queue_full() throws InterruptedException {
        CountDownLatch entered = new CountDownLatch(1); // consumer signals it entered rate limiter
        CountDownLatch release = new CountDownLatch(1); // test signals consumer to continue

        LlmExtractionQueue q = new LlmExtractionQueue(1, () -> {
            entered.countDown(); // signal: consumer is now blocked here
            try { release.await(); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        });

        // consumer picks up first task and enters rate limiter (blocks)
        q.offer(() -> Optional.empty());
        assertThat(entered.await(2, TimeUnit.SECONDS)).isTrue(); // wait until consumer is blocked

        // now fill the queue (capacity 1)
        q.offer(() -> Optional.empty());
        // this one should be dropped
        boolean accepted = q.offer(() -> Optional.empty());

        assertThat(accepted).isFalse();
        release.countDown(); // unblock consumer
        q.shutdown();
    }

    @Test
    void callback_receives_result() throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        List<Optional<ExtractedNewsEvent>> results = new ArrayList<>();
        LlmExtractionQueue q = queue(5);
        ExtractedNewsEvent event = new ExtractedNewsEvent();

        q.offer(() -> Optional.of(event), result -> {
            results.add(result);
            latch.countDown();
        });

        assertThat(latch.await(5, TimeUnit.SECONDS)).isTrue();
        assertThat(results).hasSize(1);
        assertThat(results.get(0)).contains(event);
        q.shutdown();
    }
}
