package com.agentic.trading.metacognition.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "calibration_reports")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CalibrationReport {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "report_date", nullable = false)
    private LocalDate reportDate;

    @Column(name = "overall_calibration")
    private Double overallCalibration;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "overconfident_agents", columnDefinition = "text[]")
    private String[] overconfidentAgents;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "underconfident_agents", columnDefinition = "text[]")
    private String[] underconfidentAgents;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "unstable_beliefs", columnDefinition = "jsonb")
    private String unstableBeliefs;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "recommended_adjustments", columnDefinition = "jsonb")
    private String recommendedAdjustments;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = Instant.now();
    }
}
