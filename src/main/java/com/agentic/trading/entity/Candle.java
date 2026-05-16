package com.agentic.trading.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "candles")
@IdClass(Candle.CandleId.class)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Candle {

    @Id
    @Column(nullable = false)
    private String symbol;

    @Id
    @Column(name = "interval", nullable = false)
    private String interval;

    @Id
    @Column(nullable = false)
    private Instant ts;

    @Column(nullable = false)
    private Double open;

    @Column(nullable = false)
    private Double high;

    @Column(nullable = false)
    private Double low;

    @Column(nullable = false)
    private Double close;

    @Column(nullable = false)
    private Long volume;

    @Column(name = "tick_count", nullable = false)
    private Integer tickCount;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CandleId implements Serializable {
        private String symbol;
        private String interval;
        private Instant ts;

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof CandleId other)) return false;
            return Objects.equals(symbol, other.symbol)
                && Objects.equals(interval, other.interval)
                && Objects.equals(ts, other.ts);
        }

        @Override
        public int hashCode() {
            return Objects.hash(symbol, interval, ts);
        }
    }
}
