package com.agentic.trading.propagation.repository;

import com.agentic.trading.propagation.entity.BeliefDependency;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BeliefDependencyRepository extends JpaRepository<BeliefDependency, Long> {
    List<BeliefDependency> findByIsActiveTrue();
}
