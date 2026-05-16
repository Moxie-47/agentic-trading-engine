package com.agentic.trading.repository;

import com.agentic.trading.entity.MarketEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface MarketEventRepository extends JpaRepository<MarketEvent, Long> {
    List<MarketEvent> findBySymbolAndReceivedAtAfterOrderByReceivedAtDesc(String symbol, Instant after);
    List<MarketEvent> findByEventTypeOrderByReceivedAtDesc(String eventType);
}
