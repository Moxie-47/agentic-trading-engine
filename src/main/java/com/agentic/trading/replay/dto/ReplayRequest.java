package com.agentic.trading.replay.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReplayRequest {
    private LocalDate date;
    private LocalTime from;
    private LocalTime to;
    private String ticker;
}
