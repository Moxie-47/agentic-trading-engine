package com.agentic.trading.intelligence.repository;

import com.agentic.trading.intelligence.entity.SourceCredibility;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SourceCredibilityRepository extends JpaRepository<SourceCredibility, String> {
}
