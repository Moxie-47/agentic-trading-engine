package com.agentic.trading.hypothesis.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "hypothesis_history")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class HypothesisHistory {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "hypothesis_id")
    private UUID hypothesisId;

    @Column(name = "state_from")
    private String stateFrom;

    @Column(name = "state_to")
    private String stateTo;

    @Column(name = "confidence_before")
    private Double confidenceBefore;

    @Column(name = "confidence_after")
    private Double confidenceAfter;

    @Column(name = "trigger_event_id")
    private UUID triggerEventId;

    @Column(columnDefinition = "text")
    private String reason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = Instant.now();
    }
}
