package com.agentic.trading.execution.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "execution_decisions")
@IdClass(ExecutionDecision.ExecutionDecisionId.class)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ExecutionDecision {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Id
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "decision_type", nullable = false)
    private String decisionType;

    @Column(nullable = false)
    private String symbol;

    @Column(name = "hypothesis_id")
    private UUID hypothesisId;

    private Double confidence;

    @Column(name = "risk_score")
    private Double riskScore;

    @Column(columnDefinition = "text")
    private String reasoning;

    @Column(name = "blocking_reason", columnDefinition = "text")
    private String blockingReason;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = Instant.now();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ExecutionDecisionId implements Serializable {
        private UUID id;
        private Instant createdAt;

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof ExecutionDecisionId other)) return false;
            return Objects.equals(id, other.id) && Objects.equals(createdAt, other.createdAt);
        }

        @Override
        public int hashCode() { return Objects.hash(id, createdAt); }
    }
}
