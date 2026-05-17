package com.agentic.trading.kite.repository;

import com.agentic.trading.kite.entity.RawTick;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface RawTickRepository extends JpaRepository<RawTick, RawTick.RawTickId> {

    @Query("""
        select t from RawTick t
        where t.symbol = :symbol and t.ts between :from and :to
        order by t.ts asc
    """)
    List<RawTick> findBySymbolBetween(@Param("symbol") String symbol,
                                       @Param("from") Instant from,
                                       @Param("to") Instant to);

    @Query("""
        select t from RawTick t
        where t.symbol = :symbol
        order by t.ts desc limit 1
    """)
    Optional<RawTick> findLatestBySymbol(@Param("symbol") String symbol);

    @Query("""
        select t from RawTick t
        where t.ts >= :from and t.ts < :to
        order by t.ts asc
    """)
    List<RawTick> findByTimestampBetween(@Param("from") Instant from, @Param("to") Instant to);
}
