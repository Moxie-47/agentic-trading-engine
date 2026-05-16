package com.agentic.trading.beliefs.repository;

import com.agentic.trading.beliefs.entity.BeliefMutationLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Repository
public interface BeliefMutationLogRepository extends JpaRepository<BeliefMutationLog, BeliefMutationLog.BeliefMutationLogId> {

    @Query("""
        select m from BeliefMutationLog m
        where m.beliefKey = :key and m.fieldMutated = :field and m.createdAt > :since
        order by m.createdAt desc
    """)
    List<BeliefMutationLog> findByBeliefKeyAndFieldMutatedAndCreatedAtAfter(
        @Param("key") String beliefKey,
        @Param("field") String fieldMutated,
        @Param("since") Instant since);

    @Query("select m from BeliefMutationLog m order by m.createdAt desc")
    List<BeliefMutationLog> findRecent(org.springframework.data.domain.Pageable pageable);

    @Query("select m from BeliefMutationLog m where m.beliefKey = :key order by m.createdAt desc")
    List<BeliefMutationLog> findByBeliefKey(@Param("key") String beliefKey, org.springframework.data.domain.Pageable pageable);

    @Query("select m from BeliefMutationLog m where m.createdAt between :from and :to order by m.createdAt asc")
    List<BeliefMutationLog> findByCreatedAtBetween(@Param("from") Instant from, @Param("to") Instant to);
}
