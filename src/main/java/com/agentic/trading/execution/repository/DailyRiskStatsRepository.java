package com.agentic.trading.execution.repository;

import com.agentic.trading.execution.entity.DailyRiskStats;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.Optional;

@Repository
public interface DailyRiskStatsRepository extends JpaRepository<DailyRiskStats, LocalDate> {
    Optional<DailyRiskStats> findByTradingDate(LocalDate date);
}
