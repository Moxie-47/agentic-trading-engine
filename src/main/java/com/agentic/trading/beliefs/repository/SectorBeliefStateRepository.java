package com.agentic.trading.beliefs.repository;

import com.agentic.trading.beliefs.entity.SectorBeliefState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SectorBeliefStateRepository extends JpaRepository<SectorBeliefState, Long> {
    Optional<SectorBeliefState> findBySectorName(String sectorName);
}
