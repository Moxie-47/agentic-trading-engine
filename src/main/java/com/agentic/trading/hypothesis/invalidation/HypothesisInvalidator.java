package com.agentic.trading.hypothesis.invalidation;

import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.eventsourcing.stream.CognitiveEventStreamConsumer;
import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import com.agentic.trading.hypothesis.lifecycle.HypothesisLifecycleManager;
import com.agentic.trading.hypothesis.repository.TradeHypothesisRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Subscribes to cognitive-events stream. On CONTRADICTION_DETECTED for a
 * ticker that has an active hypothesis, immediately invalidates it.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class HypothesisInvalidator {

    private final CognitiveEventStreamConsumer streamConsumer;
    private final TradeHypothesisRepository hypothesisRepo;
    private final HypothesisLifecycleManager lifecycle;

    @PostConstruct
    public void register() {
        streamConsumer.addListener(this::onRecord);
    }

    private void onRecord(MapRecord<String, String, String> record) {
        Map<String, String> v = record.getValue();
        if (!CognitiveEventType.CONTRADICTION_DETECTED.name().equals(v.get("type"))) return;
        String aggregateId = v.get("aggregateId");
        if (aggregateId == null) return;

        for (TradeHypothesis h : hypothesisRepo.findActiveHypotheses()) {
            if (aggregateId.equals(h.getSymbol())) {
                log.warn("[HYP] invalidating {} due to contradiction", h.getSymbol());
                lifecycle.invalidate(h, "Contradiction detected on " + aggregateId);
            }
        }
    }
}
