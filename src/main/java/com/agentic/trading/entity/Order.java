package com.agentic.trading.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "orders")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Order {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "external_order_id")
    private String externalOrderId;

    @Column(nullable = false)
    private String symbol;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OrderSide side;

    @Column(nullable = false)
    private Integer quantity;

    private Double price;

    @Column(nullable = false)
    private String status;

    @Column(name = "is_paper", nullable = false)
    private Boolean isPaper;

    @Column(name = "placed_at", nullable = false)
    private Instant placedAt;

    @Column(name = "filled_at")
    private Instant filledAt;

    private String notes;

    @PrePersist
    public void prePersist() {
        if (placedAt == null) placedAt = Instant.now();
        if (status == null) status = "PENDING";
        if (isPaper == null) isPaper = true;
    }
}
