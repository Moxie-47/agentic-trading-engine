package com.agentic.trading.kite.repository;

import com.agentic.trading.kite.entity.KiteSession;
import com.agentic.trading.support.AbstractDataJpaTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.Instant;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class KiteSessionRepositoryTest extends AbstractDataJpaTest {

    @Autowired private KiteSessionRepository repo;

    @Test
    void findFirstByIsActiveTrueOrderByIssuedAtDesc_returnsNewestActive() {
        // ordered intentionally so the freshest wins
        save("k", "old-tok", Instant.now().minusSeconds(120), true);
        save("k", "mid-tok", Instant.now().minusSeconds(60), true);
        KiteSession newest = save("k", "new-tok", Instant.now(), true);

        Optional<KiteSession> found = repo.findFirstByIsActiveTrueOrderByIssuedAtDesc();

        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo(newest.getId());
        assertThat(found.get().getAccessToken()).isEqualTo("new-tok");
    }

    @Test
    void findFirstByIsActiveTrueOrderByIssuedAtDesc_excludesInactive() {
        save("k", "inactive-tok", Instant.now(), false);

        assertThat(repo.findFirstByIsActiveTrueOrderByIssuedAtDesc()).isEmpty();
    }

    @Test
    void findFirstByIsActiveTrueOrderByIssuedAtDesc_emptyOnEmptyDb() {
        assertThat(repo.findFirstByIsActiveTrueOrderByIssuedAtDesc()).isEmpty();
    }

    @Test
    void prePersist_defaultsActiveAndIssuedAt() {
        KiteSession s = KiteSession.builder().apiKey("k").accessToken("t").build();

        KiteSession saved = repo.save(s);

        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getIsActive()).isTrue();
        assertThat(saved.getIssuedAt()).isNotNull();
    }

    private KiteSession save(String apiKey, String token, Instant issuedAt, boolean active) {
        return repo.save(KiteSession.builder()
            .apiKey(apiKey).accessToken(token).issuedAt(issuedAt).isActive(active).build());
    }
}
