package com.agentic.trading.portfolio.repository;

import com.agentic.trading.portfolio.entity.PortfolioSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PortfolioSnapshotRepository
    extends JpaRepository<PortfolioSnapshot, PortfolioSnapshot.PortfolioSnapshotId> {
    @Query("select s from PortfolioSnapshot s order by s.snapshotAt desc")
    List<PortfolioSnapshot> findRecent(org.springframework.data.domain.Pageable p);
}
