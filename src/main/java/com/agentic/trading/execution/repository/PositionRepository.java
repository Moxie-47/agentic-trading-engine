package com.agentic.trading.execution.repository;

import com.agentic.trading.execution.entity.Position;
import com.agentic.trading.execution.lifecycle.PositionState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface PositionRepository extends JpaRepository<Position, UUID> {

    @Query("select p from Position p where p.state in :states")
    List<Position> findByStateIn(@Param("states") Collection<PositionState> states);

    @Query("select count(p) from Position p where p.state in :states")
    long countByStateIn(@Param("states") Collection<PositionState> states);

    @Query("""
        select case when count(p) > 0 then true else false end from Position p
        where p.hypothesisId = :hypothesisId and p.state in :states
    """)
    boolean existsByHypothesisIdAndStateIn(@Param("hypothesisId") UUID hypothesisId,
                                            @Param("states") Collection<PositionState> states);

    @Query("select p from Position p where p.state = :state and p.closedAt > :since")
    List<Position> findByStateAndClosedAtAfter(@Param("state") PositionState state,
                                                @Param("since") Instant since);

    @Query("select count(p) from Position p where p.state = :state and p.closedAt > :since")
    long countByStateAndClosedAtAfter(@Param("state") PositionState state,
                                       @Param("since") Instant since);

    @Query("""
        select p from Position p
        where p.closedAt is not null and p.closedAt >= :from and p.closedAt < :to
    """)
    List<Position> findClosedBetween(@Param("from") Instant from, @Param("to") Instant to);

    @Query("select count(p) from Position p where p.hypothesisId = :hypothesisId")
    long countByHypothesisId(@Param("hypothesisId") UUID hypothesisId);
}
