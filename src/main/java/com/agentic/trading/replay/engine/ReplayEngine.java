package com.agentic.trading.replay.engine;

import com.agentic.trading.beliefs.repository.BeliefMutationLogRepository;
import com.agentic.trading.exception.NotFoundException;
import com.agentic.trading.replay.dto.CognitionTimeline;
import com.agentic.trading.replay.dto.ReplayBeliefState;
import com.agentic.trading.replay.dto.ReplayState;
import com.agentic.trading.replay.dto.TimelineEvent;
import com.agentic.trading.replay.reconstruction.BeliefStateReconstructor;
import com.agentic.trading.replay.timeline.TimelineBuilder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReplayEngine {

    private static final int MAX_SESSIONS = 5;
    private static final Duration SESSION_TTL = Duration.ofMinutes(30);

    private final TimelineBuilder timelineBuilder;
    private final BeliefStateReconstructor reconstructor;
    private final BeliefMutationLogRepository mutationLogRepo;

    private final Map<String, ReplaySession> sessions = new ConcurrentHashMap<>();

    public CognitionTimeline buildTimeline(LocalDate date, LocalTime from, LocalTime to) {
        return timelineBuilder.build(date, from, to);
    }

    public String createStepSession(LocalDate date) {
        evictIfNeeded();
        CognitionTimeline timeline = buildTimeline(date,
            LocalTime.of(9, 15), LocalTime.of(15, 30));
        String id = UUID.randomUUID().toString();
        sessions.put(id, ReplaySession.builder()
            .sessionId(id).timeline(timeline).currentIndex(0).lastAccessed(Instant.now()).build());
        return id;
    }

    public ReplayState step(String sessionId) {
        ReplaySession session = sessions.get(sessionId);
        if (session == null) throw new NotFoundException("replay session not found: " + sessionId);
        session.setLastAccessed(Instant.now());
        List<TimelineEvent> events = session.getTimeline().getEvents();
        if (session.getCurrentIndex() >= events.size()) {
            return ReplayState.builder().finished(true)
                .currentIndex(session.getCurrentIndex())
                .totalEvents(events.size()).build();
        }
        TimelineEvent ev = events.get(session.getCurrentIndex());
        session.setCurrentIndex(session.getCurrentIndex() + 1);
        ReplayBeliefState belief = reconstructor.reconstruct(
            session.getTimeline().getDate(), ev.getTimestamp());
        return ReplayState.builder()
            .event(ev).beliefAtEvent(belief)
            .currentIndex(session.getCurrentIndex())
            .totalEvents(events.size())
            .finished(false)
            .build();
    }

    public List<LocalDate> availableDates() {
        // Distinct trading dates from the last 30 days that have any mutation log.
        Instant since = Instant.now().minus(Duration.ofDays(30));
        return mutationLogRepo.findByCreatedAtBetween(since, Instant.now()).stream()
            .map(m -> m.getCreatedAt().atZone(ZoneId.of("Asia/Kolkata")).toLocalDate())
            .distinct().sorted(Comparator.reverseOrder())
            .toList();
    }

    @Scheduled(fixedRate = 60_000)
    public void evictExpired() {
        Instant cutoff = Instant.now().minus(SESSION_TTL);
        sessions.entrySet().removeIf(e -> e.getValue().getLastAccessed().isBefore(cutoff));
    }

    private void evictIfNeeded() {
        if (sessions.size() < MAX_SESSIONS) return;
        sessions.entrySet().stream()
            .min(Comparator.comparing(e -> e.getValue().getLastAccessed()))
            .ifPresent(oldest -> sessions.remove(oldest.getKey()));
    }
}
