package com.agentic.trading.agents.repository;

import com.agentic.trading.agents.entity.AgentHealthLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AgentHealthLogRepository extends JpaRepository<AgentHealthLog, UUID> {
    List<AgentHealthLog> findByAgentIdOrderByCreatedAtDesc(String agentId);
}
