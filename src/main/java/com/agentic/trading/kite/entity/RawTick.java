package com.agentic.trading.kite.entity;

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

/**
 * Raw tick from Kite Connect WebSocket. Stored in TimescaleDB hypertable.
 * Composite primary key (instrument_token, ts) for hypertable compatibility.
 */
@Entity
@Table(name = "raw_ticks")
@IdClass(RawTick.RawTickId.class)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RawTick {

    @Id
    @Column(name = "instrument_token", nullable = false)
    private Long instrumentToken;

    @Id
    @Column(nullable = false)
    private Instant ts;

    private String symbol;

    @Column(name = "last_price")
    private Double lastPrice;

    @Column(name = "last_quantity")
    private Integer lastQuantity;

    @Column(name = "average_price")
    private Double averagePrice;

    private Long volume;

    @Column(name = "buy_quantity")
    private Long buyQuantity;

    @Column(name = "sell_quantity")
    private Long sellQuantity;

    @Column(name = "ohlc_open")  private Double ohlcOpen;
    @Column(name = "ohlc_high")  private Double ohlcHigh;
    @Column(name = "ohlc_low")   private Double ohlcLow;
    @Column(name = "ohlc_close") private Double ohlcClose;

    @Column(name = "change_pct")
    private Double changePct;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String payload;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RawTickId implements Serializable {
        private Long instrumentToken;
        private Instant ts;

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof RawTickId other)) return false;
            return Objects.equals(instrumentToken, other.instrumentToken)
                && Objects.equals(ts, other.ts);
        }

        @Override
        public int hashCode() { return Objects.hash(instrumentToken, ts); }
    }
}
