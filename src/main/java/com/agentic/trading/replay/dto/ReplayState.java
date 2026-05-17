package com.agentic.trading.replay.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReplayState {
    private TimelineEvent event;
    private ReplayBeliefState beliefAtEvent;
    private int currentIndex;
    private int totalEvents;
    private boolean finished;
}
