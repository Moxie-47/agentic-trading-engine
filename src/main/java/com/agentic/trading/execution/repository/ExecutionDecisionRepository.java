package com.agentic.trading.execution.repository;

import com.agentic.trading.execution.entity.ExecutionDecision;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ExecutionDecisionRepository
    extends JpaRepository<ExecutionDecision, ExecutionDecision.ExecutionDecisionId> { }
