package com.agentic.trading.kite.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;

@Entity
@Table(name = "kite_sessions")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KiteSession {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id")
    private String userId;

    @Column(name = "api_key", nullable = false)
    private String apiKey;

    @JsonIgnore
    @Column(name = "access_token", nullable = false)
    private String accessToken;

    @JsonIgnore
    @Column(name = "public_token")
    private String publicToken;

    @JsonIgnore
    @Column(name = "refresh_token")
    private String refreshToken;

    @Column(name = "issued_at", nullable = false)
    private Instant issuedAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "is_active", nullable = false)
    private Boolean isActive;

    @PrePersist
    public void prePersist() {
        if (issuedAt == null) issuedAt = Instant.now();
        if (isActive == null) isActive = true;
    }
}
