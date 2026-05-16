package com.agentic.trading.intelligence.repository;

import com.agentic.trading.intelligence.entity.SearchResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SearchResultRepository extends JpaRepository<SearchResult, UUID> {
    List<SearchResult> findBySessionIdOrderByCreatedAtAsc(UUID sessionId);
}
