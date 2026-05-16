package com.agentic.trading.news.repository;

import com.agentic.trading.news.entity.NewsSource;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NewsSourceRepository extends JpaRepository<NewsSource, Long> {
    Optional<NewsSource> findBySourceName(String name);
    List<NewsSource> findByIsActiveTrue();
}
