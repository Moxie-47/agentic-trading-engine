package com.agentic.trading.execution.entity;

import com.agentic.trading.execution.lifecycle.PositionState;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "positions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Position {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(nullable = false)
    private String symbol;

    @Column(nullable = false)
    private String direction;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "entry_price", nullable = false)
    private Double entryPrice;

    @Column(name = "current_price")
    private Double currentPrice;

    @Column(name = "stop_loss", nullable = false)
    private Double stopLoss;

    @Column(nullable = false)
    private Double target;

    @Column(name = "exit_price")
    private Double exitPrice;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, columnDefinition = "varchar(16)")
    private PositionState state;

    @Column(name = "hypothesis_id")
    private UUID hypothesisId;

    @Column(name = "unrealized_pnl")
    private Double unrealizedPnl;

    @Column(name = "realized_pnl")
    private Double realizedPnl;

    @Column(name = "capital_deployed", nullable = false)
    private Double capitalDeployed;

    @Column(name = "entry_confidence")
    private Double entryConfidence;

    @Column(name = "exit_confidence")
    private Double exitConfidence;

    @Column(name = "entry_reason", columnDefinition = "text")
    private String entryReason;

    @Column(name = "exit_reason", columnDefinition = "text")
    private String exitReason;

    @Column(name = "is_paper_trade", nullable = false)
    private Boolean isPaperTrade;

    @Column(name = "opened_at")
    private Instant openedAt;

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = Instant.now();
        updatedAt = Instant.now();
        if (state == null) state = PositionState.ENTERING;
        if (isPaperTrade == null) isPaperTrade = true;
        if (unrealizedPnl == null) unrealizedPnl = 0.0;
    }

    @PreUpdate
    public void preUpdate() { updatedAt = Instant.now(); }
}
