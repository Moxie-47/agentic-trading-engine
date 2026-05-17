package com.agentic.trading.replay.timeline;

import com.agentic.trading.beliefs.entity.BeliefMutationLog;
import com.agentic.trading.beliefs.repository.BeliefMutationLogRepository;
import com.agentic.trading.eventsourcing.entity.CognitiveEvent;
import com.agentic.trading.eventsourcing.repository.CognitiveEventRepository;
import com.agentic.trading.news.entity.NewsArticle;
import com.agentic.trading.news.repository.NewsArticleRepository;
import com.agentic.trading.replay.dto.CognitionTimeline;
import com.agentic.trading.replay.dto.TimelineEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TimelineBuilder {

    private final CognitiveEventRepository eventRepo;
    private final BeliefMutationLogRepository mutationRepo;
    private final NewsArticleRepository newsRepo;

    public CognitionTimeline build(LocalDate date, LocalTime from, LocalTime to) {
        ZoneId ist = ZoneId.of("Asia/Kolkata");
        Instant start = date.atTime(from).atZone(ist).toInstant();
        Instant end = date.atTime(to).atZone(ist).toInstant();

        List<TimelineEvent> events = new ArrayList<>();
        for (CognitiveEvent e : eventRepo.findByCreatedAtBetween(start, end)) {
            events.add(TimelineEvent.builder()
                .timestamp(e.getCreatedAt())
                .category("COGNITIVE")
                .eventType(e.getEventType().name())
                .aggregateId(e.getAggregateType() + ":" + e.getAggregateId())
                .summary(e.getSourceAgent() == null ? "" : e.getSourceAgent())
                .source(e.getSourceAgent())
                .correlationId(e.getCorrelationId())
                .build());
        }
        for (BeliefMutationLog m : mutationRepo.findByCreatedAtBetween(start, end)) {
            events.add(TimelineEvent.builder()
                .timestamp(m.getCreatedAt())
                .category("MUTATION")
                .eventType("BELIEF_MUTATED")
                .aggregateId(m.getBeliefType() + ":" + m.getBeliefKey())
                .summary(String.format("%s %s->%s (%s)",
                    m.getFieldMutated(),
                    fmt(m.getOldValue()), fmt(m.getNewValue()),
                    m.getMutationSource()))
                .source(m.getMutationSource())
                .correlationId(m.getCorrelationId())
                .build());
        }
        for (NewsArticle n : newsRepo.findByScrapedAtBetween(start, end)) {
            events.add(TimelineEvent.builder()
                .timestamp(n.getScrapedAt())
                .category("NEWS")
                .eventType("NEWS_INGESTED")
                .aggregateId("NEWS:" + n.getId())
                .summary(n.getTitle())
                .source(n.getSourceName())
                .build());
        }
        events.sort(Comparator.comparing(TimelineEvent::getTimestamp));
        return CognitionTimeline.builder()
            .date(date).fromTime(from).toTime(to)
            .totalEvents(events.size()).events(events).build();
    }

    private String fmt(Double v) { return v == null ? "?" : String.format("%.3f", v); }
}
