package com.agentic.trading.propagation.repository;

import com.agentic.trading.propagation.entity.PropagationEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface PropagationEventRepository extends JpaRepository<PropagationEvent, UUID> {
}
