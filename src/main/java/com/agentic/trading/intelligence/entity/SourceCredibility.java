package com.agentic.trading.intelligence.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "source_credibility")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SourceCredibility {
    @Id
    @Column(name = "domain_name", nullable = false)
    private String domainName;

    @Column(name = "credibility_score", nullable = false)
    private Double credibilityScore;

    @Column(name = "financial_relevance", nullable = false)
    private Double financialRelevance;

    @Column(name = "noise_rate", nullable = false)
    private Double noiseRate;

    @Column(name = "searches_referenced")
    private Integer searchesReferenced;

    @Column(name = "useful_results")
    private Integer usefulResults;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist @PreUpdate
    public void touch() { updatedAt = Instant.now(); }
}
