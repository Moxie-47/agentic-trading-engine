package com.agentic.trading.repository;

import com.agentic.trading.entity.TradingSignal;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TradingSignalRepository extends JpaRepository<TradingSignal, Long> {
    List<TradingSignal> findBySymbolOrderByCreatedAtDesc(String symbol);
}
