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
@Table(name = "agent_performance")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentPerformance {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "agent_id", nullable = false)
    private String agentId;

    @Column(name = "evaluation_date", nullable = false)
    private LocalDate evaluationDate;

    @Column(name = "market_regime")
    private String marketRegime;

    @Column(name = "mutations_made")
    private Integer mutationsMade;

    @Column(name = "correctly_directional")
    private Integer correctlyDirectional;

    @Column(name = "incorrectly_directional")
    private Integer incorrectlyDirectional;

    @Column(name = "prediction_accuracy")
    private Double predictionAccuracy;

    @Column(name = "avg_confidence_at_mutation")
    private Double avgConfidenceAtMutation;

    @Column(name = "avg_outcome_confidence")
    private Double avgOutcomeConfidence;

    @Column(name = "calibration_error")
    private Double calibrationError;

    @Column(name = "regime_effectiveness")
    private Double regimeEffectiveness;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist @PreUpdate
    public void touch() {
        if (id == null) id = UUID.randomUUID();
        updatedAt = Instant.now();
    }
}
