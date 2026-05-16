package com.agentic.trading.agents.orchestration;

import com.agentic.trading.agents.core.AgentRegistry;
import com.agentic.trading.agents.core.CognitiveAgent;
import com.agentic.trading.eventsourcing.entity.CognitiveEvent;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.eventsourcing.repository.CognitiveEventRepository;
import com.agentic.trading.eventsourcing.stream.CognitiveEventStreamConsumer;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The recursive cognition loop.
 *
 * Subscribes to the cognitive-events stream and dispatches each event to all
 * agents that declared interest. Agent invocations run on virtual threads so
 * a slow agent can't stall the others.
 *
 * Loop safety: when an agent mutates a belief, BeliefMutationService publishes
 * BELIEF_MUTATED back onto the stream — but the cooldown manager keyed on
 * agentId() limits how often each agent can re-fire on the same wave.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RecursiveEvaluationLoop {

    private final CognitiveEventStreamConsumer streamConsumer;
    private final AgentRegistry agentRegistry;
    private final AgentCooldownManager cooldownManager;
    private final CognitiveEventRepository eventRepository;

    private final ExecutorService dispatcher = Executors.newVirtualThreadPerTaskExecutor();

    @PostConstruct
    public void register() { streamConsumer.addListener(this::onRecord); }

    private void onRecord(MapRecord<String, String, String> record) {
        var v = record.getValue();
        String typeName = v.get("type");
        if (typeName == null) return;

        CognitiveEventType type;
        try { type = CognitiveEventType.valueOf(typeName); }
        catch (IllegalArgumentException e) { return; }

        List<CognitiveAgent> subs = agentRegistry.getAgentsFor(type);
        if (subs.isEmpty()) return;

        UUID eventId;
        try { eventId = UUID.fromString(v.get("eventId")); } catch (Exception e) { return; }
        CognitiveEvent event = eventRepository.findByEventId(eventId).orElse(null);
        if (event == null) return;

        for (CognitiveAgent agent : subs) {
            if (cooldownManager.isInCooldown(agent.agentId())) continue;
            dispatcher.submit(() -> {
                try { agent.onEvent(event); }
                catch (Exception e) { log.warn("[AGENT/{}] onEvent error: {}", agent.agentId(), e.getMessage()); }
            });
        }
    }
}
