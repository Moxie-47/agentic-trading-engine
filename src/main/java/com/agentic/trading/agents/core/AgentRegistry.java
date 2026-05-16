package com.agentic.trading.agents.core;

import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationContext;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Discovers all CognitiveAgent beans and indexes them by subscribed event type.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AgentRegistry {

    private final ApplicationContext context;

    private final Map<CognitiveEventType, List<CognitiveAgent>> byEventType = new HashMap<>();
    private final List<CognitiveAgent> all = new CopyOnWriteArrayList<>();

    @PostConstruct
    public void register() {
        context.getBeansOfType(CognitiveAgent.class).values().forEach(agent -> {
            all.add(agent);
            for (CognitiveEventType t : agent.subscribedEventTypes()) {
                byEventType.computeIfAbsent(t, k -> new ArrayList<>()).add(agent);
            }
        });
        log.info("[AGENTS] registered {} agents", all.size());
    }

    public List<CognitiveAgent> getAgentsFor(CognitiveEventType type) {
        return byEventType.getOrDefault(type, List.of());
    }

    public List<CognitiveAgent> all() { return List.copyOf(all); }
}
