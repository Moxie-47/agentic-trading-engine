package com.agentic.trading.execution.safety;

import com.agentic.trading.eventsourcing.publisher.CognitiveEventPublisher;
import com.agentic.trading.execution.entity.DailyRiskStats;
import com.agentic.trading.execution.lifecycle.PositionState;
import com.agentic.trading.execution.repository.DailyRiskStatsRepository;
import com.agentic.trading.execution.repository.PositionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class KillSwitchServiceTest {

    private DailyRiskStatsRepository riskRepo;
    private PositionRepository positionRepo;
    private CognitiveEventPublisher publisher;
    private KillSwitchService svc;

    @BeforeEach
    void setUp() {
        riskRepo = Mockito.mock(DailyRiskStatsRepository.class);
        positionRepo = Mockito.mock(PositionRepository.class);
        publisher = Mockito.mock(CognitiveEventPublisher.class);
        svc = new KillSwitchService(riskRepo, positionRepo, publisher);
        ReflectionTestUtils.setField(svc, "maxDailyLoss", 500.0);
        when(riskRepo.findByTradingDate(any(LocalDate.class))).thenReturn(Optional.empty());
        when(positionRepo.countByStateAndClosedAtAfter(any(), any())).thenReturn(0L);
    }

    @Test
    void initially_notTripped() {
        assertThat(svc.isTripped()).isFalse();
        assertThat(svc.getTripReason()).isEmpty();
    }

    @Test
    void monitor_noTripWhenStatsBelowThresholdAndFewStopOuts() {
        DailyRiskStats stats = DailyRiskStats.builder()
            .tradingDate(LocalDate.now()).realizedPnl(-100.0).build();
        when(riskRepo.findByTradingDate(any())).thenReturn(Optional.of(stats));
        when(positionRepo.countByStateAndClosedAtAfter(eq(PositionState.STOPPED_OUT), any()))
            .thenReturn(1L);
        svc.monitor();
        assertThat(svc.isTripped()).isFalse();
    }

    @Test
    void monitor_tripsOnDailyLossExceedsLimit() {
        DailyRiskStats stats = DailyRiskStats.builder()
            .tradingDate(LocalDate.now()).realizedPnl(-700.0).build();
        when(riskRepo.findByTradingDate(any())).thenReturn(Optional.of(stats));
        svc.monitor();
        assertThat(svc.isTripped()).isTrue();
        assertThat(svc.getTripReason()).contains("Daily loss");
    }

    @Test
    void monitor_tripsOnThreeOrMoreStopOuts() {
        when(positionRepo.countByStateAndClosedAtAfter(eq(PositionState.STOPPED_OUT), any()))
            .thenReturn(3L);
        svc.monitor();
        assertThat(svc.isTripped()).isTrue();
        assertThat(svc.getTripReason()).contains("stop-outs");
    }

    @Test
    void manualTrip_setsTrippedTrue_andPublishesOnce() {
        svc.trip("manual");
        assertThat(svc.isTripped()).isTrue();
        assertThat(svc.getTripReason()).isEqualTo("manual");
        verify(publisher, times(1)).publish(any(), any(), any(), any(), anyString(), any());
    }

    @Test
    void manualTrip_isIdempotent_doesNotRepublish() {
        svc.trip("first");
        svc.trip("second");
        verify(publisher, times(1)).publish(any(), any(), any(), any(), anyString(), any());
        // reason stays as first trip
        assertThat(svc.getTripReason()).isEqualTo("first");
    }

    @Test
    void monitor_returnsEarly_whenAlreadyTripped() {
        svc.trip("first");
        Mockito.reset(riskRepo, positionRepo);
        svc.monitor();
        verify(riskRepo, never()).findByTradingDate(any());
        verify(positionRepo, never()).countByStateAndClosedAtAfter(any(), any());
    }

    @Test
    void reset_clearsTripAndReason() {
        svc.trip("oops");
        svc.reset();
        assertThat(svc.isTripped()).isFalse();
        assertThat(svc.getTripReason()).isEmpty();
    }
}
