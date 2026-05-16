package com.agentic.trading.portfolio.repository;

import com.agentic.trading.portfolio.entity.PerformanceRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PerformanceRecordRepository extends JpaRepository<PerformanceRecord, UUID> {
    Optional<PerformanceRecord> findByTradingDate(LocalDate date);
    List<PerformanceRecord> findAllByOrderByTradingDateDesc();
}
