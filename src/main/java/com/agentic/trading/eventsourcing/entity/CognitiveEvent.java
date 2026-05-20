package com.agentic.trading.eventsourcing.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "cognitive_events")
@IdClass(CognitiveEvent.CognitiveEventId.class)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CognitiveEvent {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Id
    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Enumerated(EnumType.STRING)
    @Column(name = "event_type", nullable = false)
    private CognitiveEventType eventType;

    @Column(name = "aggregate_id", nullable = false, columnDefinition = "TEXT")
    private String aggregateId;

    @Column(name = "aggregate_type", nullable = false)
    private String aggregateType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private String payload;

    @Column(name = "source_agent")
    private String sourceAgent;

    @Column(name = "causation_id")
    private UUID causationId;

    @Column(name = "correlation_id")
    private UUID correlationId;

    private Long version;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = Instant.now();
        if (version == null) version = System.currentTimeMillis();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CognitiveEventId implements Serializable {
        private UUID id;
        private Instant createdAt;

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof CognitiveEventId other)) return false;
            return Objects.equals(id, other.id) && Objects.equals(createdAt, other.createdAt);
        }

        @Override
        public int hashCode() { return Objects.hash(id, createdAt); }
    }
}
