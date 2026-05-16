package com.agentic.trading.hypothesis.repository;

import com.agentic.trading.hypothesis.entity.HypothesisHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface HypothesisHistoryRepository extends JpaRepository<HypothesisHistory, UUID> {
    List<HypothesisHistory> findByHypothesisIdOrderByCreatedAtAsc(UUID hypothesisId);
}
