package com.agentic.trading.ai.extraction;

import com.agentic.trading.ai.dto.ExtractedNewsEvent;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Optional;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Bounded single-consumer queue for LLM extraction work.
 *
 * <p>All 215 articles offered each cycle are accepted up to the queue capacity.
 * A single virtual-thread consumer drains tasks one-by-one, calling
 * {@code rateLimiterAcquire.run()} (blocking) before each extraction so the
 * LLM is never overwhelmed. Tasks that arrive when the queue is already full
 * are dropped at DEBUG level — this is the only discard path.
 */
@Component
@Slf4j
public class LlmExtractionQueue {

    record Task(
            Supplier<Optional<ExtractedNewsEvent>> work,
            Consumer<Optional<ExtractedNewsEvent>> callback) {
    }

    private final LinkedBlockingQueue<Task> queue;
    private final Runnable rateLimiterAcquire;
    private final AtomicBoolean running = new AtomicBoolean(true);
    private final Thread consumerThread;

    // -------------------------------------------------------------------------
    // Test constructor — no Spring context needed
    // -------------------------------------------------------------------------
    LlmExtractionQueue(int capacity, Runnable rateLimiterAcquire) {
        this.queue = new LinkedBlockingQueue<>(capacity);
        this.rateLimiterAcquire = rateLimiterAcquire;
        this.consumerThread = Thread.ofVirtual().name("llm-extraction-consumer").start(this::drain);
    }

    // -------------------------------------------------------------------------
    // Spring constructor — injected by the container
    // -------------------------------------------------------------------------
    @Autowired
    public LlmExtractionQueue(
            @Value("${trading.ai.queue-capacity:80}") int capacity,
            NewsEventExtractor extractor) {
        this(capacity, extractor::acquireRateLimitSlot);
    }

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /**
     * Enqueue a task with a result callback. Non-blocking.
     *
     * @return {@code true} if accepted, {@code false} if dropped (queue full)
     */
    public boolean offer(Supplier<Optional<ExtractedNewsEvent>> work,
                         Consumer<Optional<ExtractedNewsEvent>> callback) {
        boolean accepted = queue.offer(new Task(work, callback));
        if (!accepted) {
            log.debug("[AI-QUEUE] full (size={}), dropped", queue.size());
        }
        return accepted;
    }

    /**
     * Convenience overload — no-op callback (fire-and-forget enqueue).
     *
     * @return {@code true} if accepted, {@code false} if dropped
     */
    public boolean offer(Supplier<Optional<ExtractedNewsEvent>> work) {
        return offer(work, result -> {});
    }

    @PreDestroy
    public void shutdown() {
        running.set(false);
        consumerThread.interrupt();
    }

    // -------------------------------------------------------------------------
    // Consumer
    // -------------------------------------------------------------------------

    private void drain() {
        while (running.get() || !queue.isEmpty()) {
            Task task;
            try {
                task = queue.take();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
            try {
                rateLimiterAcquire.run();
                Optional<ExtractedNewsEvent> result = task.work().get();
                task.callback().accept(result);
            } catch (Exception e) {
                if (e instanceof InterruptedException || Thread.currentThread().isInterrupted()) {
                    Thread.currentThread().interrupt();
                    break;
                }
                log.warn("[AI-QUEUE] task failed: {}", e.getMessage());
                try { task.callback().accept(Optional.empty()); } catch (Exception cb) { /* ignore */ }
            }
        }
        log.debug("[AI-QUEUE] consumer exited");
    }
}
