package com.agentic.trading.eventsourcing.repository;

import com.agentic.trading.eventsourcing.entity.CognitiveEvent;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CognitiveEventRepository extends JpaRepository<CognitiveEvent, CognitiveEvent.CognitiveEventId> {

    @Query("select e from CognitiveEvent e where e.id = :id")
    Optional<CognitiveEvent> findByEventId(@Param("id") UUID id);

    @Query("select e from CognitiveEvent e where e.eventType = :type order by e.createdAt desc")
    List<CognitiveEvent> findRecentByType(@Param("type") CognitiveEventType type);

    @Query("select e from CognitiveEvent e where e.correlationId = :cid order by e.createdAt asc")
    List<CognitiveEvent> findByCorrelationId(@Param("cid") UUID correlationId);

    @Query("select e from CognitiveEvent e where e.createdAt between :from and :to order by e.createdAt asc")
    List<CognitiveEvent> findByCreatedAtBetween(@Param("from") Instant from, @Param("to") Instant to);

    @Query("select count(e) from CognitiveEvent e where e.createdAt > :since")
    long countByCreatedAtAfter(@Param("since") Instant since);
}
