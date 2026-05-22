package com.agentic.trading.beliefs.service;

import com.agentic.trading.beliefs.repository.MarketBeliefStateRepository;
import com.agentic.trading.beliefs.repository.SectorBeliefStateRepository;
import com.agentic.trading.beliefs.repository.TickerBeliefStateRepository;
import com.agentic.trading.hypothesis.repository.TradeHypothesisRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
@RequiredArgsConstructor
@Slf4j
public class BeliefResetService {

    private static final String RESET_KEY = "last_belief_reset_date";

    private final TickerBeliefStateRepository tickerRepo;
    private final MarketBeliefStateRepository marketRepo;
    private final SectorBeliefStateRepository sectorRepo;
    private final TradeHypothesisRepository hypothesisRepo;
    private final JdbcTemplate jdbc;

    @EventListener(ApplicationReadyEvent.class)
    public void resetOnStartup() {
        String today = LocalDate.now().toString();
        String last = jdbc.query(
            "SELECT value FROM system_property WHERE key = ?",
            rs -> rs.next() ? rs.getString("value") : null,
            RESET_KEY
        );
        if (today.equals(last)) {
            log.info("[RESET] Already reset today ({}), skipping boot reset", today);
            return;
        }
        executeWithDeadlockRetry(today);
    }

    @Transactional
    public void executeWithDeadlockRetry(String today) {
        int attempts = 0;
        while (true) {
            try {
                int tickers = tickerRepo.resetAllToNeutral();
                int market = marketRepo.resetToNeutral();
                int sectors = sectorRepo.resetAllToNeutral();
                int hypotheses = hypothesisRepo.invalidateActiveHypotheses();
                log.info("[RESET] Boot reset complete: {} tickers, {} market, {} sectors reset; {} hypotheses invalidated",
                    tickers, market, sectors, hypotheses);
                jdbc.update(
                    "INSERT INTO system_property(key, value) VALUES(?, ?) ON CONFLICT(key) DO UPDATE SET value = EXCLUDED.value",
                    RESET_KEY, today
                );
                return;
            } catch (org.springframework.dao.CannotAcquireLockException |
                     org.springframework.dao.DeadlockLoserDataAccessException e) {
                attempts++;
                if (attempts >= 3) {
                    log.error("[RESET] Boot reset failed after {} attempts due to deadlock: {}", attempts, e.getMessage());
                    throw e;
                }
                log.warn("[RESET] Deadlock on boot reset attempt {}, retrying in 500ms...", attempts);
                try { Thread.sleep(500); } catch (InterruptedException ie) { Thread.currentThread().interrupt(); return; }
            }
        }
    }
}
