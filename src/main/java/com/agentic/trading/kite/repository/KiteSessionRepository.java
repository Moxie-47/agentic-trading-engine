package com.agentic.trading.kite.repository;

import com.agentic.trading.kite.entity.KiteSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface KiteSessionRepository extends JpaRepository<KiteSession, Long> {
    Optional<KiteSession> findFirstByIsActiveTrueOrderByIssuedAtDesc();
}
