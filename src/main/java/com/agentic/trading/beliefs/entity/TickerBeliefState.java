package com.agentic.trading.beliefs.entity;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "ticker_belief_states")
@Data
public class TickerBeliefState {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String symbol;

    @Column(name = "sector_name")
    private String sectorName;

    @Column(name = "bullish_confidence", nullable = false)
    private Double bullishConfidence = 0.5;

    @Column(name = "bearish_confidence", nullable = false)
    private Double bearishConfidence = 0.5;

    @Column(name = "volume_confidence")
    private Double volumeConfidence = 0.5;

    @Column(name = "news_sentiment")
    private Double newsSentiment = 0.5;

    @Column(name = "contradiction_score")
    private Double contradictionScore = 0.0;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "supporting_beliefs", columnDefinition = "jsonb")
    private String supportingBeliefs = "[]";

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "invalidating_beliefs", columnDefinition = "jsonb")
    private String invalidatingBeliefs = "[]";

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
