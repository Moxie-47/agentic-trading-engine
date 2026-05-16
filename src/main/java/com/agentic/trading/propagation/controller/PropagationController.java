package com.agentic.trading.propagation.controller;

import com.agentic.trading.constant.ApiPaths;
import com.agentic.trading.propagation.graph.BeliefDependencyGraph;
import com.agentic.trading.propagation.graph.DependencyEdge;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(ApiPaths.PROPAGATION)
@RequiredArgsConstructor
public class PropagationController {

    private final BeliefDependencyGraph graph;

    @GetMapping("/graph")
    public Map<String, Object> fullGraph() {
        List<DependencyEdge> edges = graph.allEdges();
        return Map.of(
            "edgeCount", edges.size(),
            "edges", edges
        );
    }
}
