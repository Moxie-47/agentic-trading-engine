package com.agentic.trading.portfolio.entity;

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
@Table(name = "portfolio_snapshots")
@IdClass(PortfolioSnapshot.PortfolioSnapshotId.class)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PortfolioSnapshot {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Id
    @Column(name = "snapshot_at", nullable = false)
    private Instant snapshotAt;

    @Column(name = "total_capital", nullable = false)
    private Double totalCapital;

    @Column(name = "deployed_capital", nullable = false)
    private Double deployedCapital;

    @Column(nullable = false)
    private Double cash;

    @Column(name = "unrealized_pnl")
    private Double unrealizedPnl;

    @Column(name = "realized_pnl_today")
    private Double realizedPnlToday;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "sector_exposure", columnDefinition = "jsonb")
    private String sectorExposure;

    @Column(name = "position_count")
    private Integer positionCount;

    @Column(name = "sharpe_ratio_est")
    private Double sharpeRatioEst;

    @Column(name = "max_drawdown")
    private Double maxDrawdown;

    @Column(name = "win_rate")
    private Double winRate;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (snapshotAt == null) snapshotAt = Instant.now();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PortfolioSnapshotId implements Serializable {
        private UUID id;
        private Instant snapshotAt;

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof PortfolioSnapshotId other)) return false;
            return Objects.equals(id, other.id) && Objects.equals(snapshotAt, other.snapshotAt);
        }

        @Override
        public int hashCode() { return Objects.hash(id, snapshotAt); }
    }
}
