package com.agentic.trading.metacognition.entity;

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
@Table(name = "instability_events")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class InstabilityEvent {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "instability_type", nullable = false)
    private String instabilityType;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "affected_beliefs", columnDefinition = "text[]")
    private String[] affectedBeliefs;

    private Double amplitude;

    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    @Column(name = "detected_at", nullable = false)
    private Instant detectedAt;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (detectedAt == null) detectedAt = Instant.now();
    }
}
