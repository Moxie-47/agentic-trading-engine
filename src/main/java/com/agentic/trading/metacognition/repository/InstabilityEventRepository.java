package com.agentic.trading.metacognition.repository;

import com.agentic.trading.metacognition.entity.InstabilityEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface InstabilityEventRepository extends JpaRepository<InstabilityEvent, UUID> {
    List<InstabilityEvent> findByDetectedAtAfterOrderByDetectedAtDesc(Instant since);
}
