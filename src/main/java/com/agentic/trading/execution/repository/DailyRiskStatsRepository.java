package com.agentic.trading.execution.repository;

import com.agentic.trading.execution.entity.DailyRiskStats;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface DailyRiskStatsRepository extends JpaRepository<DailyRiskStats, LocalDate> {
    Optional<DailyRiskStats> findByTradingDate(LocalDate date);

    @Modifying
    @Query("UPDATE DailyRiskStats s SET " +
           "s.realizedPnl = COALESCE(s.realizedPnl, 0) + :pnlDelta, " +
           "s.positionsOpened = COALESCE(s.positionsOpened, 0) + :opened, " +
           "s.positionsClosed = COALESCE(s.positionsClosed, 0) + :closed " +
           "WHERE s.tradingDate = :date")
    int atomicBump(@Param("date") LocalDate date,
                   @Param("pnlDelta") double pnlDelta,
                   @Param("opened") int opened,
                   @Param("closed") int closed);
}
