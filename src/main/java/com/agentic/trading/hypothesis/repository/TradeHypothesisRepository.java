package com.agentic.trading.hypothesis.repository;

import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import com.agentic.trading.hypothesis.lifecycle.HypothesisState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Repository
public interface TradeHypothesisRepository extends JpaRepository<TradeHypothesis, UUID> {

    @Query("""
        select h from TradeHypothesis h
        where h.state in :states
        order by h.confidence desc
    """)
    List<TradeHypothesis> findByStateIn(@Param("states") Collection<HypothesisState> states);

    @Query("""
        select h from TradeHypothesis h
        where h.state in ('CREATED','REINFORCED','STABLE','WEAKENING')
        order by h.confidence desc
    """)
    List<TradeHypothesis> findActiveHypotheses();

    @Query("""
        select case when count(h) > 0 then true else false end from TradeHypothesis h
        where h.symbol = :symbol and h.state in :states
    """)
    boolean existsBySymbolAndStateIn(@Param("symbol") String symbol,
                                      @Param("states") Collection<HypothesisState> states);
}
