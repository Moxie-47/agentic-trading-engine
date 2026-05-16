package com.agentic.trading.memory.repository;

import com.agentic.trading.memory.entity.RegimeMemory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface RegimeMemoryRepository extends JpaRepository<RegimeMemory, UUID> {
    List<RegimeMemory> findByRegimeType(String regimeType);
}
