package com.agentic.trading.memory.entity;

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
@Table(name = "episodic_memory")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EpisodicMemory {
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "memory_type", nullable = false)
    private String memoryType;

    private String title;
    private String summary;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private String payload;

    @Column(name = "market_regime")
    private String marketRegime;

    @Column(name = "trading_session")
    private LocalDate tradingSession;

    @Column(name = "importance_score")
    private Double importanceScore;

    @Column(name = "recall_count")
    private Integer recallCount;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = Instant.now();
        if (importanceScore == null) importanceScore = 0.5;
        if (recallCount == null) recallCount = 0;
    }
}
