package com.agentic.trading.kite;

import com.agentic.trading.kite.config.KiteProperties;
import com.agentic.trading.kite.entity.RawTick;
import com.agentic.trading.kite.repository.RawTickRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zerodhatech.kiteconnect.kitehttp.exceptions.KiteException;
import com.zerodhatech.models.Tick;
import com.zerodhatech.ticker.KiteTicker;
import com.zerodhatech.ticker.OnConnect;
import com.zerodhatech.ticker.OnDisconnect;
import com.zerodhatech.ticker.OnError;
import com.zerodhatech.ticker.OnTicks;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

/**
 * Kite Connect WebSocket client (v4.0.0).
 *
 * Boots only when {@code kite.enabled=true} AND credentials are present.
 * Subscribes to {@code kite.instrument-tokens} in the configured mode, parses
 * each {@link Tick} into a {@link RawTick} row, and persists in batches.
 *
 * Live mode is the only path that produces real ticks — in paper-trading mode
 * the same ticks still drive belief updates and candle aggregation.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class KiteTickerClient {

    private final KiteProperties props;
    private final KiteSessionManager sessionManager;
    private final RawTickRepository rawTickRepository;
    private final ObjectMapper objectMapper;
    private final InstrumentSymbolResolver symbolResolver;
    private final TickerFeedGuard feedGuard;

    private volatile KiteTicker ticker;
    private final java.util.concurrent.atomic.AtomicLong tickCount = new java.util.concurrent.atomic.AtomicLong();
    private volatile boolean firstTickLogged = false;

    @PostConstruct
    public void start() {
        if (!props.isEnabled()) {
            log.info("[KITE] ticker disabled (kite.enabled=false); skipping connect");
            return;
        }
        var session = sessionManager.bootstrap();
        if (session.isEmpty()) {
            log.warn("[KITE] ticker enabled but no usable session; check env vars or run OAuth via /api/kite/auth");
            return;
        }
        String accessToken = sessionManager.activeAccessToken().orElse(null);
        if (accessToken == null) {
            log.warn("[KITE] no active access token resolved; ticker not starting");
            return;
        }
        if (props.getInstrumentTokens() == null || props.getInstrumentTokens().isEmpty()) {
            log.warn("[KITE] ticker enabled but kite.instrument-tokens is empty; nothing to subscribe");
            return;
        }

        try {
            ticker = new KiteTicker(accessToken, props.getApiKey());
            ticker.setTryReconnection(true);
            ticker.setMaximumRetries(Math.max(1, props.getMaxReconnectRetries()));
            ticker.setMaximumRetryInterval(Math.max(5, props.getMaxReconnectIntervalSec()));

            ArrayList<Long> tokens = new ArrayList<>(props.getInstrumentTokens());
            String mode = resolveMode(props.getTickerMode());

            ticker.setOnConnectedListener(new OnConnect() {
                @Override
                public void onConnected() {
                    log.info("[KITE] connected; subscribing {} tokens mode={}", tokens.size(), mode);
                    ticker.subscribe(tokens);
                    ticker.setMode(tokens, mode);
                }
            });

            ticker.setOnDisconnectedListener(new OnDisconnect() {
                @Override
                public void onDisconnected() {
                    log.warn("[KITE] disconnected");
                }
            });

            ticker.setOnErrorListener(new OnError() {
                @Override
                public void onError(Exception exception) {
                    log.error("[KITE] ws error: {}", exception.toString());
                }
                @Override
                public void onError(KiteException kiteException) {
                    log.error("[KITE] kite error: code={} msg={}",
                        kiteException.code, kiteException.message);
                }
                @Override
                public void onError(String error) {
                    log.error("[KITE] error: {}", error);
                }
            });

            ticker.setOnTickerArrivalListener(new OnTicks() {
                @Override
                public void onTicks(ArrayList<Tick> ticks) {
                    if (ticks != null && !ticks.isEmpty()) {
                        tickCount.addAndGet(ticks.size());
                        if (!firstTickLogged) {
                            firstTickLogged = true;
                            Tick first = ticks.get(0);
                            log.info("[KITE] first tick received! token={} ltp={} vol={}",
                                first.getInstrumentToken(), first.getLastTradedPrice(), first.getVolumeTradedToday());
                        }
                    }
                    persist(ticks);
                }
            });

            ticker.connect();
        } catch (KiteException e) {
            log.error("[KITE] failed to configure ticker: code={} msg={}", e.code, e.message);
        } catch (Exception e) {
            log.error("[KITE] failed to start ticker", e);
        }
    }

    /** Reconnect after instrument tokens have been populated at runtime. */
    public void reconnect() {
        stop();
        start();
    }

    @org.springframework.scheduling.annotation.Scheduled(fixedRate = 30_000, initialDelay = 30_000)
    public void logTickStats() {
        long count = tickCount.getAndSet(0);
        if (count > 0) {
            log.info("[KITE] ticks received: {} in last 30s", count);
        }
    }

    @PreDestroy
    public void stop() {
        if (ticker != null && ticker.isConnectionOpen()) {
            try {
                ticker.disconnect();
                log.info("[KITE] ticker disconnected on shutdown");
            } catch (Exception e) {
                log.warn("[KITE] error on disconnect: {}", e.toString());
            }
        }
    }

    @Transactional
    protected void persist(ArrayList<Tick> ticks) {
        if (ticks == null || ticks.isEmpty()) return;
        feedGuard.recordTicks();
        Instant now = Instant.now();
        for (Tick t : ticks) {
            try {
                long token = t.getInstrumentToken();
                Instant ts = t.getTickTimestamp() != null
                    ? t.getTickTimestamp().toInstant()
                    : now;
                String symbol = symbolResolver.resolve(token);
                if (symbol == null) symbol = String.valueOf(token);
                RawTick row = RawTick.builder()
                    .instrumentToken(token)
                    .ts(ts)
                    .symbol(symbol)
                    .lastPrice(nullIfZero(t.getLastTradedPrice()))
                    .lastQuantity((int) t.getLastTradedQuantity())
                    .averagePrice(nullIfZero(t.getAverageTradePrice()))
                    .volume(t.getVolumeTradedToday())
                    .buyQuantity((long) t.getTotalBuyQuantity())
                    .sellQuantity((long) t.getTotalSellQuantity())
                    .ohlcOpen(nullIfZero(t.getOpenPrice()))
                    .ohlcHigh(nullIfZero(t.getHighPrice()))
                    .ohlcLow(nullIfZero(t.getLowPrice()))
                    .ohlcClose(nullIfZero(t.getClosePrice()))
                    .changePct(t.getChange())
                    .payload(toJson(t))
                    .build();
                rawTickRepository.save(row);
            } catch (Exception e) {
                log.warn("[KITE] failed to persist tick token={}: {}",
                    t.getInstrumentToken(), e.toString());
            }
        }
    }

    private Double nullIfZero(double v) {
        return v == 0.0 ? null : v;
    }

    private String toJson(Tick t) {
        try {
            Map<String, Object> snap = new HashMap<>();
            snap.put("oi", t.getOi());
            snap.put("oiDayHigh", t.getOpenInterestDayHigh());
            snap.put("oiDayLow", t.getOpenInterestDayLow());
            snap.put("lastTradedTime", t.getLastTradedTime() != null
                ? t.getLastTradedTime().toInstant().toString() : null);
            snap.put("mode", t.getMode());
            snap.put("tradable", t.isTradable());
            return objectMapper.writeValueAsString(snap);
        } catch (JsonProcessingException e) {
            return null;
        }
    }

    private String resolveMode(String configured) {
        if (configured == null) return KiteTicker.modeFull;
        return switch (configured.trim().toLowerCase()) {
            case "modeltp", "ltp"     -> KiteTicker.modeLTP;
            case "modequote", "quote" -> KiteTicker.modeQuote;
            default                   -> KiteTicker.modeFull;
        };
    }
}
