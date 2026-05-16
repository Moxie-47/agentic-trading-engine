package com.agentic.trading.intelligence.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "search_results")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchResult {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "session_id")
    private UUID sessionId;

    @Column(columnDefinition = "varchar(1024)")
    private String url;

    @Column(columnDefinition = "text")
    private String title;

    @Column(columnDefinition = "text")
    private String snippet;

    @Column(name = "scraped_content", columnDefinition = "text")
    private String scrapedContent;

    @Column(name = "relevance_score")
    private Double relevanceScore;

    @Column(name = "noise_score")
    private Double noiseScore;

    @JdbcTypeCode(SqlTypes.ARRAY)
    @Column(name = "tickers_found", columnDefinition = "text[]")
    private String[] tickersFound;

    @Column(name = "sentiment_score")
    private Double sentimentScore;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = Instant.now();
    }
}
