package com.agentic.trading.beliefs.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "sector_belief_states")
@Data
public class SectorBeliefState {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "sector_name", unique = true, nullable = false)
    private String sectorName;

    @Column(name = "momentum_confidence", nullable = false)
    private Double momentumConfidence = 0.5;

    @Column(name = "sentiment_confidence", nullable = false)
    private Double sentimentConfidence = 0.5;

    @Column(name = "flow_direction", nullable = false)
    private String flowDirection = "NEUTRAL";

    @Column(name = "rotation_score")
    private Double rotationScore = 0.0;

    @Column(name = "contradiction_score")
    private Double contradictionScore = 0.0;

    @Column(name = "last_mutation_reason")
    private String lastMutationReason;

    @Column(name = "last_causation_event")
    private UUID lastCausationEvent;

    @Column(name = "confidence_version", nullable = false)
    private Long confidenceVersion = 0L;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist @PreUpdate
    public void touch() {
        updatedAt = Instant.now();
        if (confidenceVersion == null) confidenceVersion = 0L;
        confidenceVersion++;
    }
}
