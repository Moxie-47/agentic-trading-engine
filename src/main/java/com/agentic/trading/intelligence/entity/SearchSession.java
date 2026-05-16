package com.agentic.trading.intelligence.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "search_sessions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SearchSession {
    @Id
    @Column(name = "id", nullable = false)
    private UUID id;

    @Column(name = "trigger_type", nullable = false)
    private String triggerType;

    @Column(name = "trigger_context")
    private String triggerContext;

    @Column(name = "query_used", nullable = false)
    private String queryUsed;

    @Column(name = "results_count")
    private Integer resultsCount;

    @Column(name = "useful_results")
    private Integer usefulResults;

    @Column(name = "belief_mutations_caused")
    private Integer beliefMutationsCaused;

    @Column(name = "duration_ms")
    private Long durationMs;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @PrePersist
    public void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = Instant.now();
    }
}
