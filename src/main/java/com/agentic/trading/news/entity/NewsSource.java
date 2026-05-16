package com.agentic.trading.news.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "news_sources")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NewsSource {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "source_name", unique = true, nullable = false)
    private String sourceName;

    @Column(name = "source_url")
    private String sourceUrl;

    @Column(name = "rss_url")
    private String rssUrl;

    @Column(name = "source_type", nullable = false)
    private String sourceType;

    @Column(name = "reliability_score", nullable = false)
    private Double reliabilityScore;

    @Column(name = "predictive_score", nullable = false)
    private Double predictiveScore;

    @Column(name = "noise_score", nullable = false)
    private Double noiseScore;

    @Column(name = "articles_indexed")
    private Integer articlesIndexed;

    @Column(name = "is_active")
    private Boolean isActive;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist @PreUpdate
    public void touch() { updatedAt = Instant.now(); }
}
