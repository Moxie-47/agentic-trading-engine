package com.agentic.trading.ai.introspection;

import com.agentic.trading.ai.config.AiProperties;
import com.agentic.trading.beliefs.entity.BeliefMutationLog;
import com.agentic.trading.beliefs.repository.BeliefMutationLogRepository;
import com.agentic.trading.beliefs.service.BeliefMutatedAppEvent;
import com.agentic.trading.constant.WebSocketTopics;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.data.domain.PageRequest;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Reacts asynchronously to large belief mutations by asking the narrator
 * to explain why the belief shifted, then pushes the explanation to the
 * intelligence WebSocket topic for the dashboard.
 *
 * Only fires for ticker mutations whose absolute delta is >= 0.10. Heavy
 * mutations are rare; rate-limit is implicit in the source mutation cadence.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class BeliefIntrospectionListener {

    private static final double LARGE_DELTA = 0.10;

    private final AiProperties props;
    private final BeliefIntrospectionNarrator narrator;
    private final BeliefMutationLogRepository mutationLogRepo;
    private final SimpMessagingTemplate broker;

    @EventListener
    @Async("virtualThreadExecutor")
    public void onMutation(BeliefMutatedAppEvent event) {
        if (!props.isEnabled()) return;
        if (!"TICKER".equals(event.beliefType())
            || !"bullish_confidence".equals(event.fieldMutated())) return;
        if (Math.abs(event.newValue() - event.oldValue()) < LARGE_DELTA) return;
        try {
            List<BeliefMutationLog> recent = mutationLogRepo.findByBeliefKey(
                event.beliefKey(), PageRequest.of(0, 10));
            String narrative = narrator.narrate(event.beliefKey(), event.newValue(), recent);
            if (narrative == null || narrative.isBlank()) return;
            broker.convertAndSend(WebSocketTopics.INTELLIGENCE, Map.of(
                "type", "introspection",
                "symbol", event.beliefKey(),
                "confidence", event.newValue(),
                "narrative", narrative
            ));
            log.info("[AI] introspection narrated for {} delta={}",
                event.beliefKey(),
                String.format("%.3f", event.newValue() - event.oldValue()));
        } catch (Exception e) {
            log.warn("[AI] introspection failed for {}: {}", event.beliefKey(), e.getMessage());
        }
    }
}
