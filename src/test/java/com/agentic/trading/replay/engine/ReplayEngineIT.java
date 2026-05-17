package com.agentic.trading.replay.engine;

import com.agentic.trading.beliefs.entity.BeliefMutationLog;
import com.agentic.trading.beliefs.repository.BeliefMutationLogRepository;
import com.agentic.trading.exception.NotFoundException;
import com.agentic.trading.replay.dto.ReplayState;
import com.agentic.trading.support.AbstractIntegrationTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ReplayEngineIT extends AbstractIntegrationTest {

    @Autowired private ReplayEngine engine;
    @Autowired private BeliefMutationLogRepository mutationRepo;

    @BeforeEach
    void clean() {
        mutationRepo.deleteAllInBatch();
        // wipe sessions map (private field) to isolate from prior tests
        @SuppressWarnings("unchecked")
        Map<String, ReplaySession> sessions = (Map<String, ReplaySession>)
            ReflectionTestUtils.getField(engine, "sessions");
        if (sessions != null) sessions.clear();
    }

    private void seedMutation(LocalDate date) {
        Instant ts = date.atTime(10, 0).atZone(ZoneId.of("Asia/Kolkata")).toInstant();
        mutationRepo.save(BeliefMutationLog.builder()
            .id(UUID.randomUUID()).createdAt(ts)
            .beliefType("TICKER").beliefKey("RELIANCE")
            .fieldMutated("bullish_confidence")
            .oldValue(0.5).newValue(0.6).mutationDelta(0.1)
            .mutationSource("test").build());
    }

    @Test
    void createStepSession_returnsNewSessionId() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        seedMutation(today);
        String id = engine.createStepSession(today);
        assertThat(id).isNotBlank();
        assertThat(UUID.fromString(id)).isNotNull();
    }

    @Test
    void createStepSession_evictsOldest_atCap() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        seedMutation(today);
        for (int i = 0; i < 6; i++) {
            engine.createStepSession(today);
        }
        @SuppressWarnings("unchecked")
        Map<String, ReplaySession> sessions = (Map<String, ReplaySession>)
            ReflectionTestUtils.getField(engine, "sessions");
        assertThat(sessions).hasSizeLessThanOrEqualTo(5);
    }

    @Test
    void step_throws404_whenSessionUnknown() {
        assertThatThrownBy(() -> engine.step("does-not-exist"))
            .isInstanceOf(NotFoundException.class);
    }

    @Test
    void step_returnsFinishedTrue_whenExhausted() {
        // No mutations for this date -> timeline is empty
        LocalDate empty = LocalDate.of(1999, 1, 1);
        String sid = engine.createStepSession(empty);
        ReplayState s = engine.step(sid);
        assertThat(s.isFinished()).isTrue();
        assertThat(s.getTotalEvents()).isZero();
    }

    @Test
    void step_advancesIndex_acrossEvents() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        seedMutation(today);
        seedMutation(today);
        String sid = engine.createStepSession(today);
        ReplayState s1 = engine.step(sid);
        assertThat(s1.isFinished()).isFalse();
        assertThat(s1.getCurrentIndex()).isEqualTo(1);
        ReplayState s2 = engine.step(sid);
        assertThat(s2.getCurrentIndex()).isEqualTo(2);
        ReplayState s3 = engine.step(sid);
        assertThat(s3.isFinished()).isTrue();
    }

    @Test
    void availableDates_returnsDistinctDescending() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        seedMutation(today);
        seedMutation(today.minusDays(1));
        seedMutation(today.minusDays(2));
        var dates = engine.availableDates();
        assertThat(dates).contains(today, today.minusDays(1), today.minusDays(2));
        // descending
        assertThat(dates.get(0)).isAfterOrEqualTo(dates.get(dates.size() - 1));
    }

    @Test
    void evictExpired_removesStaleSessions() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        seedMutation(today);
        String id = engine.createStepSession(today);

        @SuppressWarnings("unchecked")
        Map<String, ReplaySession> sessions = (Map<String, ReplaySession>)
            ReflectionTestUtils.getField(engine, "sessions");
        // Backdate lastAccessed by 1 hour
        sessions.get(id).setLastAccessed(Instant.now().minusSeconds(3_600));
        engine.evictExpired();
        assertThat(sessions).doesNotContainKey(id);
    }

    @Test
    void evictExpired_keepsActiveSessions() {
        LocalDate today = LocalDate.now(ZoneId.of("Asia/Kolkata"));
        seedMutation(today);
        String id = engine.createStepSession(today);
        engine.evictExpired();
        @SuppressWarnings("unchecked")
        Map<String, ReplaySession> sessions = (Map<String, ReplaySession>)
            ReflectionTestUtils.getField(engine, "sessions");
        assertThat(sessions).containsKey(id);
    }
}
