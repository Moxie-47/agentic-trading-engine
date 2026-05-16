package com.agentic.trading.agents.controller;

import com.agentic.trading.agents.core.AgentRegistry;
import com.agentic.trading.agents.entity.AgentMutation;
import com.agentic.trading.agents.entity.CognitiveAgentEntity;
import com.agentic.trading.agents.repository.AgentMutationRepository;
import com.agentic.trading.agents.repository.CognitiveAgentRepository;
import com.agentic.trading.constant.ApiPaths;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping(ApiPaths.AGENTS)
@RequiredArgsConstructor
public class AgentController {

    private final AgentRegistry registry;
    private final CognitiveAgentRepository agentRepository;
    private final AgentMutationRepository mutationRepository;

    @GetMapping
    public List<Map<String, Object>> agents() {
        Map<String, CognitiveAgentEntity> persistence = agentRepository.findAll().stream()
            .collect(java.util.stream.Collectors.toMap(CognitiveAgentEntity::getAgentId, a -> a));
        return registry.all().stream().map(a -> {
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("agentId", a.agentId());
            row.put("displayName", a.displayName());
            row.put("reliability", a.reliabilityScore());
            row.put("health", a.health().name());
            row.put("subscribed", a.subscribedEventTypes());
            CognitiveAgentEntity p = persistence.get(a.agentId());
            if (p != null) {
                row.put("totalMutations", p.getTotalMutations());
                row.put("correctMutations", p.getCorrectMutations());
                row.put("lastActive", p.getLastActive());
            }
            return row;
        }).toList();
    }

    @GetMapping("/{id}/mutations")
    public List<AgentMutation> mutations(@PathVariable String id,
                                          @RequestParam(defaultValue = "50") int limit) {
        return mutationRepository.findRecentByAgent(id,
            PageRequest.of(0, Math.max(1, Math.min(500, limit))));
    }

    @GetMapping("/{id}/health")
    public Map<String, Object> health(@PathVariable String id) {
        return registry.all().stream()
            .filter(a -> a.agentId().equals(id))
            .findFirst()
            .map(a -> {
                Map<String, Object> out = new LinkedHashMap<>();
                out.put("agentId", a.agentId());
                out.put("health", a.health().name());
                out.put("reliability", a.reliabilityScore());
                return out;
            })
            .orElseGet(() -> Map.of("error", "unknown agent: " + id));
    }
}
