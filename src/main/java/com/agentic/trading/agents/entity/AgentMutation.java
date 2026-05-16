package com.agentic.trading.agents.entity;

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
@Table(name = "agent_mutations")
@IdClass(AgentMutation.AgentMutationId.class)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AgentMutation {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Id
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "agent_id", nullable = false)
    private String agentId;

    @Column(name = "belief_type", nullable = false)
    private String beliefType;

    @Column(name = "belief_key", nullable = false)
    private String beliefKey;

    @Column(name = "field_mutated", nullable = false)
    private String fieldMutated;

    @Column(name = "old_confidence")
    private Double oldConfidence;

    @Column(name = "new_confidence")
    private Double newConfidence;

    private String reasoning;

    @Column(name = "correlation_id")
    private UUID correlationId;

    @Column(name = "was_correct")
    private Boolean wasCorrect;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = Instant.now();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AgentMutationId implements Serializable {
        private UUID id;
        private Instant createdAt;

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof AgentMutationId other)) return false;
            return Objects.equals(id, other.id) && Objects.equals(createdAt, other.createdAt);
        }

        @Override
        public int hashCode() { return Objects.hash(id, createdAt); }
    }
}
