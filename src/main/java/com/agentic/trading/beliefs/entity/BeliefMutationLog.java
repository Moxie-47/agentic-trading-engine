package com.agentic.trading.beliefs.entity;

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
@Table(name = "belief_mutation_log")
@IdClass(BeliefMutationLog.BeliefMutationLogId.class)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BeliefMutationLog {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Id
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "belief_type", nullable = false)
    private String beliefType;

    @Column(name = "belief_key", nullable = false)
    private String beliefKey;

    @Column(name = "field_mutated", nullable = false)
    private String fieldMutated;

    @Column(name = "old_value")
    private Double oldValue;

    @Column(name = "new_value")
    private Double newValue;

    @Column(name = "mutation_delta")
    private Double mutationDelta;

    @Column(name = "mutation_source", nullable = false)
    private String mutationSource;

    @Column(name = "causation_event")
    private UUID causationEvent;

    @Column(name = "correlation_id")
    private UUID correlationId;

    private String reasoning;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = Instant.now();
    }

    public String reasoningTruncated(int max) {
        if (reasoning == null) return "";
        return reasoning.length() <= max ? reasoning : reasoning.substring(0, max) + "…";
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BeliefMutationLogId implements Serializable {
        private UUID id;
        private Instant createdAt;

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof BeliefMutationLogId other)) return false;
            return Objects.equals(id, other.id) && Objects.equals(createdAt, other.createdAt);
        }

        @Override
        public int hashCode() { return Objects.hash(id, createdAt); }
    }
}
