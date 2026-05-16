package com.agentic.trading.news.repository;

import com.agentic.trading.news.entity.NewsImpactEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface NewsImpactEventRepository extends JpaRepository<NewsImpactEvent, UUID> {
    List<NewsImpactEvent> findByTickerOrderByCreatedAtDesc(String ticker);
    List<NewsImpactEvent> findBySectorOrderByCreatedAtDesc(String sector);
}
