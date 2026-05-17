package com.agentic.trading.kite;

import com.agentic.trading.kite.config.KiteProperties;
import com.agentic.trading.kite.entity.KiteSession;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class KiteOAuthBootstrapRunnerTest {

    private KiteProperties props;
    private KiteSessionManager sessionManager;
    private KiteOAuthBootstrapRunner runner;

    @BeforeEach
    void setUp() {
        props = new KiteProperties();
        sessionManager = mock(KiteSessionManager.class);
        runner = new KiteOAuthBootstrapRunner(props, sessionManager);
        ReflectionTestUtils.setField(runner, "timeoutSeconds", 1L);
    }

    @Test
    void run_returnsImmediately_whenKiteDisabled() throws Exception {
        props.setEnabled(false);
        long t = System.currentTimeMillis();
        runner.run(new DefaultApplicationArguments());
        assertThat(System.currentTimeMillis() - t).isLessThan(500);
    }

    @Test
    void run_returnsImmediately_whenSessionAlreadyActive() throws Exception {
        props.setEnabled(true);
        props.setApiKey("k");
        when(sessionManager.activeAccessToken()).thenReturn(Optional.of("abc"));
        long t = System.currentTimeMillis();
        runner.run(new DefaultApplicationArguments());
        assertThat(System.currentTimeMillis() - t).isLessThan(500);
    }

    @Test
    void run_unblocks_whenSessionAcquiredEventFires() throws Exception {
        props.setEnabled(true);
        props.setApiKey("k");
        when(sessionManager.activeAccessToken()).thenReturn(Optional.empty());
        ReflectionTestUtils.setField(runner, "timeoutSeconds", 5L);

        CompletableFuture<Void> done = CompletableFuture.runAsync(() -> {
            try { runner.run(new DefaultApplicationArguments()); }
            catch (Exception e) { throw new RuntimeException(e); }
        });

        Thread.sleep(200);
        runner.onSessionAcquired(new KiteSessionAcquiredEvent(new KiteSession()));

        done.get(3, TimeUnit.SECONDS);
        assertThat(done.isDone()).isTrue();
    }

    @Test
    void run_timesOut_whenNoEventArrives() throws Exception {
        props.setEnabled(true);
        props.setApiKey("k");
        when(sessionManager.activeAccessToken()).thenReturn(Optional.empty());
        long t = System.currentTimeMillis();
        runner.run(new DefaultApplicationArguments());
        long elapsed = System.currentTimeMillis() - t;
        assertThat(elapsed).isBetween(900L, 2500L);
    }
}
