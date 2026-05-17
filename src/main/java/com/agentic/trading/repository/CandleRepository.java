package com.agentic.trading.repository;

import com.agentic.trading.entity.Candle;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface CandleRepository extends JpaRepository<Candle, Candle.CandleId> {

    @Query("""
        select c from Candle c
        where c.symbol = :symbol and c.interval = :interval
        order by c.ts desc
    """)
    List<Candle> findRecentInternal(@Param("symbol") String symbol,
                                    @Param("interval") String interval,
                                    Pageable pageable);

    /**
     * Most recent N candles for a (symbol, interval) in ascending time order.
     */
    default List<Candle> findRecentBySymbol(String symbol, String interval, int n) {
        List<Candle> desc = findRecentInternal(symbol, interval,
            org.springframework.data.domain.PageRequest.of(0, n));
        return desc.reversed();
    }

    @Query("""
        select c from Candle c
        where c.symbol = :symbol and c.interval = :interval
          and c.ts between :from and :to
        order by c.ts asc
    """)
    List<Candle> findBySymbolAndTimestampBetween(@Param("symbol") String symbol,
                                                  @Param("from") Instant from,
                                                  @Param("to") Instant to,
                                                  @Param("interval") String interval);

    @Query("""
        select c from Candle c
        where c.symbol = :symbol and c.interval = :interval
        order by c.ts desc limit 1
    """)
    Optional<Candle> findLatest(@Param("symbol") String symbol, @Param("interval") String interval);

    @Query("""
        select distinct c.symbol from Candle c
        where c.interval = :interval
          and c.ts between :from and :to
    """)
    List<String> findDistinctSymbolsByIntervalAndTimestampBetween(
        @Param("interval") String interval,
        @Param("from") Instant from,
        @Param("to") Instant to);
}
