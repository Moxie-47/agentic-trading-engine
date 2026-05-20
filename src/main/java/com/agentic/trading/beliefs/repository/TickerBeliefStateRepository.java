package com.agentic.trading.beliefs.repository;

import com.agentic.trading.beliefs.entity.TickerBeliefState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

@Repository
public interface TickerBeliefStateRepository extends JpaRepository<TickerBeliefState, Long> {

    Optional<TickerBeliefState> findBySymbol(String symbol);

    @Query("select t from TickerBeliefState t where t.bullishConfidence > :threshold")
    List<TickerBeliefState> findByBullishConfidenceGreaterThan(@Param("threshold") double threshold);

    @Query("select t from TickerBeliefState t where t.bearishConfidence > :threshold")
    List<TickerBeliefState> findByBearishConfidenceGreaterThan(@Param("threshold") double threshold);

    @Query("select t from TickerBeliefState t where t.contradictionScore > :threshold")
    List<TickerBeliefState> findByContradictionScoreGreaterThan(@Param("threshold") double threshold);

    @Query("select t from TickerBeliefState t where t.updatedAt > :since")
    List<TickerBeliefState> findActiveSince(@Param("since") Instant since);

    default List<TickerBeliefState> findActiveWithinHours(int hours) {
        return findActiveSince(Instant.now().minus(hours, ChronoUnit.HOURS));
    }
}
