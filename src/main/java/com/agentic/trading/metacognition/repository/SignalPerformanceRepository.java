package com.agentic.trading.metacognition.repository;

import com.agentic.trading.metacognition.entity.SignalPerformance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SignalPerformanceRepository extends JpaRepository<SignalPerformance, UUID> {
    List<SignalPerformance> findByMarketRegimeOrderByAccuracyDesc(String regime);
}
