package com.agentic.trading.propagation.graph;

import com.agentic.trading.propagation.entity.BeliefDependency;
import com.agentic.trading.propagation.repository.BeliefDependencyRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory belief dependency graph. Loaded from belief_dependencies on
 * startup and hot-reloaded every 5 minutes.
 *
 * Key format: "TYPE:KEY" (e.g. "SECTOR:IT", "MARKET:MARKET").
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BeliefDependencyGraph {

    private final BeliefDependencyRepository repository;

    private final Map<String, List<DependencyEdge>> downstream = new ConcurrentHashMap<>();
    private final List<DependencyEdge> allEdges = Collections.synchronizedList(new ArrayList<>());

    @PostConstruct
    public void load() { reload(); }

    @Scheduled(fixedRate = 300_000)
    public void reload() {
        try {
            List<BeliefDependency> rows = repository.findByIsActiveTrue();
            Map<String, List<DependencyEdge>> next = new HashMap<>();
            List<DependencyEdge> nextAll = new ArrayList<>(rows.size());
            for (BeliefDependency r : rows) {
                DependencyEdge edge = DependencyEdge.builder()
                    .sourceType(r.getSourceType()).sourceKey(r.getSourceKey())
                    .targetType(r.getTargetType()).targetKey(r.getTargetKey())
                    .dependencyType(r.getDependencyType())
                    .propagationWeight(r.getPropagationWeight())
                    .build();
                next.computeIfAbsent(key(r.getSourceType(), r.getSourceKey()), k -> new ArrayList<>()).add(edge);
                nextAll.add(edge);
            }
            downstream.clear();
            downstream.putAll(next);
            synchronized (allEdges) { allEdges.clear(); allEdges.addAll(nextAll); }
            log.info("[GRAPH] reloaded {} edges, {} source nodes", rows.size(), next.size());
        } catch (Exception e) {
            log.warn("[GRAPH] reload failed: {}", e.getMessage());
        }
    }

    public List<DependencyEdge> getDownstreamEdges(String sourceType, String sourceKey) {
        return downstream.getOrDefault(key(sourceType, sourceKey), List.of());
    }

    public List<DependencyEdge> allEdges() {
        synchronized (allEdges) { return List.copyOf(allEdges); }
    }

    private static String key(String type, String k) { return type + ":" + k; }
}
