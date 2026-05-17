package com.agentic.trading.metacognition.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "signal_performance")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SignalPerformance {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "signal_type", nullable = false)
    private String signalType;

    @Column(name = "market_regime")
    private String marketRegime;

    private Double accuracy;

    @Column(name = "sample_count")
    private Integer sampleCount;

    @Column(name = "avg_follow_through_pct")
    private Double avgFollowThroughPct;

    @Column(name = "evaluation_date", nullable = false)
    private LocalDate evaluationDate;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist @PreUpdate
    public void touch() {
        if (id == null) id = UUID.randomUUID();
        updatedAt = Instant.now();
    }
}
