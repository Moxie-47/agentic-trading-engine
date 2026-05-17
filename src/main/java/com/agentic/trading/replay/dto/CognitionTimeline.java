package com.agentic.trading.replay.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CognitionTimeline {
    private LocalDate date;
    private LocalTime fromTime;
    private LocalTime toTime;
    private int totalEvents;
    private List<TimelineEvent> events;
}
