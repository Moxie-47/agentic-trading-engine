package com.agentic.trading.news.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "news_impact_events")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class NewsImpactEvent {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "article_id")
    private UUID articleId;

    private String ticker;
    private String sector;

    @Column(name = "impact_score", nullable = false)
    private Double impactScore;

    @Column(nullable = false)
    private Double confidence;

    @Column(name = "event_type")
    private String eventType;

    @Column(name = "expected_horizon")
    private String expectedHorizon;

    @Column(name = "causation_event_id")
    private UUID causationEventId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = Instant.now();
    }
}
