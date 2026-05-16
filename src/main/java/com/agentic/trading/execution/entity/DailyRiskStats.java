package com.agentic.trading.execution.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "daily_risk_stats")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DailyRiskStats {
    @Id
    @Column(name = "trading_date", nullable = false)
    private LocalDate tradingDate;

    @Column(name = "realized_pnl")
    private Double realizedPnl;

    @Column(name = "unrealized_pnl")
    private Double unrealizedPnl;

    @Column(name = "max_drawdown")
    private Double maxDrawdown;

    @Column(name = "positions_opened")
    private Integer positionsOpened;

    @Column(name = "positions_closed")
    private Integer positionsClosed;

    @Column(name = "kill_switch_hit")
    private Boolean killSwitchHit;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist @PreUpdate
    public void touch() { updatedAt = Instant.now(); }
}
