package com.agentic.trading.replay.simulation;

import com.agentic.trading.replay.dto.CognitionTimeline;
import com.agentic.trading.replay.dto.TimelineEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * What-if scenario filter: replays a timeline with one agent's events
 * removed. Useful for measuring an agent's contribution post-hoc.
 */
@Service
@RequiredArgsConstructor
public class ReplaySimulator {

    public CognitionTimeline withoutAgent(CognitionTimeline base, String agentIdOrSource) {
        List<TimelineEvent> filtered = base.getEvents().stream()
            .filter(e -> e.getSource() == null || !e.getSource().equalsIgnoreCase(agentIdOrSource))
            .toList();
        return CognitionTimeline.builder()
            .date(base.getDate())
            .fromTime(base.getFromTime())
            .toTime(base.getToTime())
            .totalEvents(filtered.size())
            .events(filtered)
            .build();
    }
}
