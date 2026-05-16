package com.agentic.trading.propagation.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "propagation_events")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PropagationEvent {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "trigger_event_id", nullable = false)
    private UUID triggerEventId;

    @Column(name = "trigger_belief_key", nullable = false)
    private String triggerBeliefKey;

    @Column(name = "propagation_depth", nullable = false)
    private Integer propagationDepth;

    @Column(name = "beliefs_affected", nullable = false)
    private Integer beliefsAffected;

    @Column(name = "correlation_id")
    private UUID correlationId;

    @Column(name = "duration_ms")
    private Long durationMs;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = Instant.now();
    }
}
