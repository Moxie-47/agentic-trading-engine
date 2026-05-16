package com.agentic.trading.news.repository;

import com.agentic.trading.news.entity.NewsArticle;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface NewsArticleRepository extends JpaRepository<NewsArticle, NewsArticle.NewsArticleId> {

    @Query("select a from NewsArticle a order by a.scrapedAt desc")
    List<NewsArticle> findRecent(Pageable pageable);

    @Query("select a from NewsArticle a where a.url = :url order by a.scrapedAt desc")
    List<NewsArticle> findByUrl(@Param("url") String url, Pageable pageable);

    @Query("select a from NewsArticle a where a.contentHash = :hash order by a.scrapedAt desc")
    List<NewsArticle> findByContentHash(@Param("hash") String hash, Pageable pageable);

    @Query(value = "select * from news_articles where :symbol = ANY(tickers_mentioned) order by scraped_at desc limit :lim",
           nativeQuery = true)
    List<NewsArticle> findByTickerMentioned(@Param("symbol") String symbol, @Param("lim") int limit);

    @Query(value = "select * from news_articles where lower(title) like lower(concat('%', :q, '%')) order by scraped_at desc limit :lim",
           nativeQuery = true)
    List<NewsArticle> searchByTitle(@Param("q") String query, @Param("lim") int limit);

    @Query("select a from NewsArticle a where a.scrapedAt between :from and :to order by a.scrapedAt asc")
    List<NewsArticle> findByScrapedAtBetween(@Param("from") Instant from, @Param("to") Instant to);
}
