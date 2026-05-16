package com.agentic.trading.hypothesis.entity;

import com.agentic.trading.hypothesis.lifecycle.HypothesisState;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "trade_hypotheses")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TradeHypothesis {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(nullable = false)
    private String symbol;

    @Column(nullable = false)
    private String direction;

    @Column(nullable = false)
    private Double confidence;

    @Column(name = "expected_move_pct")
    private Double expectedMovePct;

    @Column(name = "contradiction_score")
    private Double contradictionScore;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(16)")
    private HypothesisState state;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "supporting_beliefs", columnDefinition = "jsonb")
    private String supportingBeliefs;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "invalidating_signals", columnDefinition = "jsonb")
    private String invalidatingSignals;

    @Column(name = "entry_price_hint")
    private Double entryPriceHint;

    @Column(name = "stop_loss_hint")
    private Double stopLossHint;

    @Column(name = "target_hint")
    private Double targetHint;

    @Column(name = "expected_horizon")
    private String expectedHorizon;

    @Column(name = "creation_reason", columnDefinition = "text")
    private String creationReason;

    @Column(name = "last_reevaluation_at")
    private Instant lastReevaluationAt;

    @Column(name = "invalidation_reason", columnDefinition = "text")
    private String invalidationReason;

    @Column(name = "confidence_version")
    private Long confidenceVersion;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = Instant.now();
        if (updatedAt == null) updatedAt = Instant.now();
        if (state == null) state = HypothesisState.CREATED;
        if (confidenceVersion == null) confidenceVersion = 0L;
    }

    @PreUpdate
    public void preUpdate() {
        updatedAt = Instant.now();
        if (confidenceVersion == null) confidenceVersion = 0L;
        confidenceVersion++;
    }
}
