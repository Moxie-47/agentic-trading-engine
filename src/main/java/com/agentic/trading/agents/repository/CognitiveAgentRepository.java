package com.agentic.trading.agents.repository;

import com.agentic.trading.agents.entity.CognitiveAgentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface CognitiveAgentRepository extends JpaRepository<CognitiveAgentEntity, String> {
}
