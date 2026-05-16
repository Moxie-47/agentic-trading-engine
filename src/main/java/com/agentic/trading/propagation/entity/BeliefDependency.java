package com.agentic.trading.propagation.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "belief_dependencies",
       uniqueConstraints = @UniqueConstraint(columnNames = {"source_type","source_key","target_type","target_key"}))
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BeliefDependency {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "source_type", nullable = false)
    private String sourceType;

    @Column(name = "source_key", nullable = false)
    private String sourceKey;

    @Column(name = "target_type", nullable = false)
    private String targetType;

    @Column(name = "target_key", nullable = false)
    private String targetKey;

    @Column(name = "dependency_type", nullable = false)
    private String dependencyType;

    @Column(name = "propagation_weight", nullable = false)
    private Double propagationWeight;

    @Column(name = "is_active")
    private Boolean isActive;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    public void prePersist() {
        if (createdAt == null) createdAt = Instant.now();
        if (isActive == null) isActive = true;
    }
}
