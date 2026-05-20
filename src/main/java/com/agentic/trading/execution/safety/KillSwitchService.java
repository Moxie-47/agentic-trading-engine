package com.agentic.trading.execution.safety;

import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.eventsourcing.publisher.CognitiveEventPublisher;
import com.agentic.trading.execution.lifecycle.PositionState;
import com.agentic.trading.execution.repository.DailyRiskStatsRepository;
import com.agentic.trading.execution.repository.PositionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Global kill switch. Trips on:
 *  - daily realized loss > trading.max-daily-loss
 *  - >= 3 STOPPED_OUT positions in the last hour
 * Manual REST trip/reset also supported.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class KillSwitchService {

    private final DailyRiskStatsRepository riskStatsRepo;
    private final PositionRepository positionRepository;
    private final CognitiveEventPublisher eventPublisher;

    @Value("${trading.max-daily-loss:500}")
    private double maxDailyLoss;

    private final AtomicBoolean tripped = new AtomicBoolean(false);
    private final AtomicReference<String> reason = new AtomicReference<>("");

    @Scheduled(fixedRate = 30_000)
    public void monitor() {
        if (tripped.get()) return;
        double unrealizedTotal = positionRepository.findByStateIn(
                List.of(PositionState.ENTERING, PositionState.ACTIVE)).stream()
            .mapToDouble(p -> p.getUnrealizedPnl() != null ? p.getUnrealizedPnl() : 0.0)
            .sum();
        riskStatsRepo.findByTradingDate(LocalDate.now()).ifPresent(stats -> {
            double realized = stats.getRealizedPnl() != null ? stats.getRealizedPnl() : 0.0;
            double totalLoss = realized + unrealizedTotal;
            if (totalLoss < -maxDailyLoss) {
                trip("Daily loss limit exceeded (realized + unrealized): " + String.format("%.2f", totalLoss));
            }
        });
        long stoppedOut = positionRepository.countByStateAndClosedAtAfter(
            PositionState.STOPPED_OUT,
            Instant.now().minus(Duration.ofHours(1))
        );
        if (stoppedOut >= 3) {
            trip("3+ stop-outs in last hour (" + stoppedOut + ")");
        }
    }

    public void trip(String why) {
        if (tripped.compareAndSet(false, true)) {
            reason.set(why);
            log.error("[KILL SWITCH] TRIPPED: {}", why);
            try {
                eventPublisher.publish(CognitiveEventType.KILL_SWITCH_TRIGGERED,
                    "KILL_SWITCH", "EXECUTION", Map.of("reason", why),
                    "KillSwitchService", null);
            } catch (Exception ignore) { }
        }
    }

    public void reset() {
        tripped.set(false);
        reason.set("");
        log.info("[KILL SWITCH] reset");
    }

    public boolean isTripped() { return tripped.get(); }
    public String getTripReason() { return reason.get(); }
}
