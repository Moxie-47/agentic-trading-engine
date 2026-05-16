package com.agentic.trading.beliefs.repository;

import com.agentic.trading.beliefs.entity.MarketBeliefState;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface MarketBeliefStateRepository extends JpaRepository<MarketBeliefState, Long> {
    /**
     * Returns the singleton market belief row (id=1 inserted by V5 migration).
     * If somehow missing (e.g. test wipe), creates a new default row.
     */
    @Query("select m from MarketBeliefState m order by m.id asc")
    java.util.List<MarketBeliefState> findOrdered();

    default MarketBeliefState findSingleton() {
        return findOrdered().stream().findFirst()
            .orElseGet(() -> save(new MarketBeliefState()));
    }
}
