package com.agentic.trading.intelligence.repository;

import com.agentic.trading.intelligence.entity.SearchSession;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface SearchSessionRepository extends JpaRepository<SearchSession, UUID> {
    @Query("select s from SearchSession s order by s.createdAt desc")
    List<SearchSession> findRecent(Pageable pageable);
}
