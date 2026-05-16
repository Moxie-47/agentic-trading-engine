package com.agentic.trading.beliefs.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "market_belief_states")
@Data
public class MarketBeliefState {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "bullish_confidence", nullable = false)
    private Double bullishConfidence = 0.5;

    @Column(name = "bearish_confidence", nullable = false)
    private Double bearishConfidence = 0.5;

    @Column(name = "volatility_confidence", nullable = false)
    private Double volatilityConfidence = 0.5;

    @Column(name = "active_regime", nullable = false)
    private String activeRegime = "UNKNOWN";

    @Column(name = "nifty_trend", nullable = false)
    private String niftyTrend = "NEUTRAL";

    @Column(name = "india_vix_level")
    private Double indiaVixLevel;

    @Column(name = "fii_sentiment")
    private Double fiiSentiment = 0.5;

    @Column(name = "dii_sentiment")
    private Double diiSentiment = 0.5;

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
