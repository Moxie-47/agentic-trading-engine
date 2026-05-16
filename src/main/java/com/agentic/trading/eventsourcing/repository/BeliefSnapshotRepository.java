package com.agentic.trading.eventsourcing.repository;

import com.agentic.trading.eventsourcing.entity.BeliefSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface BeliefSnapshotRepository extends JpaRepository<BeliefSnapshot, UUID> {
    List<BeliefSnapshot> findBySnapshotTypeOrderByCreatedAtDesc(String snapshotType);
}
