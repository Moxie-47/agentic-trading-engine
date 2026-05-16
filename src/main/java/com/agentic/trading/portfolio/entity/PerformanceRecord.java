package com.agentic.trading.portfolio.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "performance_records")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PerformanceRecord {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "trading_date", unique = true, nullable = false)
    private LocalDate tradingDate;

    @Column(name = "realized_pnl", nullable = false)
    private Double realizedPnl;

    @Column(name = "unrealized_pnl")
    private Double unrealizedPnl;

    @Column(name = "trades_count")
    private Integer tradesCount;

    @Column(name = "win_count")
    private Integer winCount;

    @Column(name = "loss_count")
    private Integer lossCount;

    @Column(name = "avg_win")
    private Double avgWin;

    @Column(name = "avg_loss")
    private Double avgLoss;

    @Column(name = "profit_factor")
    private Double profitFactor;

    @Column(name = "max_drawdown")
    private Double maxDrawdown;

    @Column(name = "market_regime")
    private String marketRegime;

    @Column(columnDefinition = "text")
    private String notes;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
    }
}
