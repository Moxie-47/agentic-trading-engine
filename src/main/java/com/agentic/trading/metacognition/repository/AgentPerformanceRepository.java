package com.agentic.trading.metacognition.repository;

import com.agentic.trading.metacognition.entity.AgentPerformance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface AgentPerformanceRepository extends JpaRepository<AgentPerformance, UUID> {
    List<AgentPerformance> findByEvaluationDate(LocalDate date);
    List<AgentPerformance> findByAgentIdOrderByEvaluationDateDesc(String agentId);

    @Query("select avg(p.predictionAccuracy) from AgentPerformance p where p.agentId = :id")
    Double averageAccuracyForAgent(@Param("id") String agentId);
}
