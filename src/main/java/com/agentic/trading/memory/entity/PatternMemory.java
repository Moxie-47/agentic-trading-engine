package com.agentic.trading.memory.entity;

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
@Table(name = "pattern_memory")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PatternMemory {
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "pattern_name", unique = true, nullable = false)
    private String patternName;

    @Column(name = "pattern_type", nullable = false)
    private String patternType;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "trigger_conditions", columnDefinition = "jsonb", nullable = false)
    private String triggerConditions;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "expected_outcome", columnDefinition = "jsonb", nullable = false)
    private String expectedOutcome;

    @Column(name = "observed_count")
    private Integer observedCount = 0;

    @Column(name = "success_count")
    private Integer successCount = 0;

    private Double accuracy = 0.0;

    @Column(name = "last_seen")
    private Instant lastSeen;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (updatedAt == null) updatedAt = Instant.now();
    }

    @PreUpdate
    public void preUpdate() { updatedAt = Instant.now(); }
}
