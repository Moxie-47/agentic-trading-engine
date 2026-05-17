package com.agentic.trading.kite;

import com.agentic.trading.kite.config.KiteProperties;
import com.agentic.trading.kite.entity.KiteSession;
import com.agentic.trading.kite.repository.KiteSessionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.context.ApplicationEventPublisher;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for KiteSessionManager covering token resolution and bootstrap
 * behavior. The OAuth exchange path requires real Kite SDK + network so it is
 * not unit-tested here (covered indirectly by AbstractLiveKiteTest descendants).
 */
class KiteSessionManagerUnitTest {

    private KiteProperties props;
    private KiteSessionRepository repo;
    private ApplicationEventPublisher events;
    private KiteSessionManager mgr;

    @BeforeEach
    void setUp() {
        props = new KiteProperties();
        repo = mock(KiteSessionRepository.class);
        events = mock(ApplicationEventPublisher.class);
        mgr = new KiteSessionManager(props, repo, events);
    }

    @Test
    void activeAccessToken_prefersDbRowOverEnvVar() {
        props.setAccessToken("env-token");
        KiteSession active = KiteSession.builder()
            .id(1L).apiKey("k").accessToken("db-token")
            .issuedAt(Instant.now()).isActive(true).build();
        when(repo.findFirstByIsActiveTrueOrderByIssuedAtDesc()).thenReturn(Optional.of(active));

        assertThat(mgr.activeAccessToken()).contains("db-token");
    }

    @Test
    void activeAccessToken_fallsBackToEnvWhenDbEmpty() {
        props.setAccessToken("env-token");
        when(repo.findFirstByIsActiveTrueOrderByIssuedAtDesc()).thenReturn(Optional.empty());

        assertThat(mgr.activeAccessToken()).contains("env-token");
    }

    @Test
    void activeAccessToken_emptyWhenBlankEnvAndNoDb() {
        props.setAccessToken("");
        when(repo.findFirstByIsActiveTrueOrderByIssuedAtDesc()).thenReturn(Optional.empty());

        assertThat(mgr.activeAccessToken()).isEmpty();
    }

    @Test
    void activeAccessToken_emptyWhenDbRowBlank_andNoEnv() {
        KiteSession blank = KiteSession.builder()
            .id(1L).apiKey("k").accessToken("").issuedAt(Instant.now()).isActive(true).build();
        when(repo.findFirstByIsActiveTrueOrderByIssuedAtDesc()).thenReturn(Optional.of(blank));

        assertThat(mgr.activeAccessToken()).isEmpty();
    }

    @Test
    void client_emptyWhenApiKeyBlank() {
        props.setApiKey("");
        assertThat(mgr.client()).isEmpty();
    }

    @Test
    void client_emptyWhenNoActiveToken() {
        props.setApiKey("the-key");
        when(repo.findFirstByIsActiveTrueOrderByIssuedAtDesc()).thenReturn(Optional.empty());
        assertThat(mgr.client()).isEmpty();
    }

    @Test
    void client_returnsKiteConnectWithAccessTokenSet() {
        props.setApiKey("the-key");
        props.setUserId("USER1");
        KiteSession active = KiteSession.builder()
            .id(2L).apiKey("the-key").accessToken("access-1")
            .issuedAt(Instant.now()).isActive(true).build();
        when(repo.findFirstByIsActiveTrueOrderByIssuedAtDesc()).thenReturn(Optional.of(active));

        assertThat(mgr.client()).isPresent();
        // Second call also returns it (same instance, no re-bind because token unchanged)
        assertThat(mgr.client()).isPresent();
    }

    @Test
    void bootstrap_returnsExistingActiveSession() {
        KiteSession existing = KiteSession.builder().id(7L).apiKey("k").accessToken("t").build();
        when(repo.findFirstByIsActiveTrueOrderByIssuedAtDesc()).thenReturn(Optional.of(existing));

        Optional<KiteSession> result = mgr.bootstrap();

        assertThat(result).contains(existing);
        verify(repo, never()).save(any());
    }

    @Test
    void bootstrap_returnsEmptyWhenApiKeyMissing() {
        props.setApiKey("");
        props.setAccessToken("t");
        when(repo.findFirstByIsActiveTrueOrderByIssuedAtDesc()).thenReturn(Optional.empty());

        assertThat(mgr.bootstrap()).isEmpty();
        verify(repo, never()).save(any());
    }

    @Test
    void bootstrap_returnsEmptyWhenAccessTokenMissing() {
        props.setApiKey("k");
        props.setAccessToken("");
        when(repo.findFirstByIsActiveTrueOrderByIssuedAtDesc()).thenReturn(Optional.empty());

        assertThat(mgr.bootstrap()).isEmpty();
        verify(repo, never()).save(any());
    }

    @Test
    void bootstrap_seedsNewActiveSessionFromEnvCreds() {
        props.setApiKey("the-key");
        props.setApiSecret("the-secret");
        props.setAccessToken("the-token");
        props.setUserId("U1");
        when(repo.findFirstByIsActiveTrueOrderByIssuedAtDesc()).thenReturn(Optional.empty());
        when(repo.save(any(KiteSession.class)))
            .thenAnswer(inv -> { KiteSession s = inv.getArgument(0); s.setId(42L); return s; });

        Optional<KiteSession> seeded = mgr.bootstrap();

        assertThat(seeded).isPresent();
        ArgumentCaptor<KiteSession> cap = ArgumentCaptor.forClass(KiteSession.class);
        verify(repo).save(cap.capture());
        KiteSession saved = cap.getValue();
        assertThat(saved.getApiKey()).isEqualTo("the-key");
        assertThat(saved.getAccessToken()).isEqualTo("the-token");
        assertThat(saved.getUserId()).isEqualTo("U1");
        assertThat(saved.getIsActive()).isTrue();
    }

    @Test
    void activeSession_delegatesToRepository() {
        KiteSession s = KiteSession.builder().id(11L).build();
        when(repo.findFirstByIsActiveTrueOrderByIssuedAtDesc()).thenReturn(Optional.of(s));

        assertThat(mgr.activeSession()).contains(s);
    }
}
