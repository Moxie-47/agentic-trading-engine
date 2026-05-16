package com.agentic.trading.agents.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;

@Entity
@Table(name = "cognitive_agents")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CognitiveAgentEntity {

    @Id
    @Column(name = "agent_id", nullable = false)
    private String agentId;

    @Column(name = "display_name")
    private String displayName;

    @Column(name = "agent_type")
    private String agentType;

    @Column(name = "reliability_score", nullable = false)
    private Double reliabilityScore;

    @Column(name = "health_status", nullable = false)
    private String healthStatus;

    @Column(name = "total_mutations")
    private Long totalMutations;

    @Column(name = "correct_mutations")
    private Long correctMutations;

    @Column(name = "last_active")
    private Instant lastActive;

    @Column(name = "last_health_check")
    private Instant lastHealthCheck;

    @Column(name = "cooldown_until")
    private Instant cooldownUntil;

    @Column(name = "is_enabled")
    private Boolean isEnabled;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb")
    private String config;
}
