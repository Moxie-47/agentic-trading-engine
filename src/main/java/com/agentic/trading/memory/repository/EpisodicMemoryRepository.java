package com.agentic.trading.memory.repository;

import com.agentic.trading.memory.entity.EpisodicMemory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface EpisodicMemoryRepository extends JpaRepository<EpisodicMemory, UUID> {
    List<EpisodicMemory> findByMarketRegimeOrderByImportanceScoreDesc(String marketRegime);
    List<EpisodicMemory> findByMemoryTypeOrderByCreatedAtDesc(String memoryType);
}
