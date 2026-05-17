package com.agentic.trading.replay.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

/**
 * Unified record across cognitive events, mutations, news, agent activity,
 * hypotheses, positions for replay timeline.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TimelineEvent {
    private Instant timestamp;
    private String category;       // COGNITIVE, MUTATION, NEWS, AGENT, HYPOTHESIS, POSITION
    private String eventType;
    private String aggregateId;
    private String summary;
    private String source;
    private UUID correlationId;
}
