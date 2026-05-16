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
@Table(name = "regime_memory")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RegimeMemory {
    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "regime_type", nullable = false)
    private String regimeType;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "key_characteristics", columnDefinition = "jsonb")
    private String keyCharacteristics;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "effective_strategies", columnDefinition = "jsonb")
    private String effectiveStrategies;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "ineffective_signals", columnDefinition = "jsonb")
    private String ineffectiveSignals;

    @Column(name = "avg_volatility")
    private Double avgVolatility;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = Instant.now();
    }
}
