package com.agentic.trading.news.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "news_articles")
@IdClass(NewsArticle.NewsArticleId.class)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NewsArticle {

    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Id
    @Column(name = "scraped_at", nullable = false)
    private Instant scrapedAt;

    @Column(name = "source_name", nullable = false)
    private String sourceName;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "text")
    private String content;

    @Column(columnDefinition = "text")
    private String summary;

    @Column(nullable = false)
    private String url;

    @Column(name = "content_hash")
    private String contentHash;

    @Column(name = "published_at")
    private Instant publishedAt;

    @Column(name = "tickers_mentioned", columnDefinition = "text[]")
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.ARRAY)
    private String[] tickersMentioned;

    @Column(name = "sectors_mentioned", columnDefinition = "text[]")
    @org.hibernate.annotations.JdbcTypeCode(org.hibernate.type.SqlTypes.ARRAY)
    private String[] sectorsMentioned;

    @Column(name = "sentiment_score")
    private Double sentimentScore;

    @Column(name = "relevance_score")
    private Double relevanceScore;

    @Column(name = "event_type")
    private String eventType;

    @Column(name = "is_processed")
    private Boolean isProcessed;

    @Column(name = "processing_errors")
    private String processingErrors;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (scrapedAt == null) scrapedAt = Instant.now();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class NewsArticleId implements Serializable {
        private UUID id;
        private Instant scrapedAt;

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof NewsArticleId other)) return false;
            return Objects.equals(id, other.id) && Objects.equals(scrapedAt, other.scrapedAt);
        }

        @Override
        public int hashCode() { return Objects.hash(id, scrapedAt); }
    }
}
