package com.agentic.trading.agents.repository;

import com.agentic.trading.agents.entity.AgentMutation;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface AgentMutationRepository extends JpaRepository<AgentMutation, AgentMutation.AgentMutationId> {

    @Query("select m from AgentMutation m where m.agentId = :id order by m.createdAt desc")
    List<AgentMutation> findRecentByAgent(@Param("id") String agentId, Pageable pageable);

    @Query("select m from AgentMutation m where m.createdAt > :since")
    List<AgentMutation> findSince(@Param("since") Instant since);
}
