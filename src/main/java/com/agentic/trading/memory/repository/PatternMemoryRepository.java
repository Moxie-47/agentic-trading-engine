package com.agentic.trading.memory.repository;

import com.agentic.trading.memory.entity.PatternMemory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface PatternMemoryRepository extends JpaRepository<PatternMemory, UUID> {
    Optional<PatternMemory> findByPatternName(String name);
}
