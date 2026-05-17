package com.agentic.trading.replay.engine;

import com.agentic.trading.replay.dto.CognitionTimeline;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReplaySession {
    private String sessionId;
    private CognitionTimeline timeline;
    private int currentIndex;
    private Instant lastAccessed;
}
