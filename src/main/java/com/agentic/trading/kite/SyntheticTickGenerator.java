package com.agentic.trading.kite;

import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.eventsourcing.publisher.CognitiveEventPublisher;
import com.agentic.trading.kite.config.KiteProperties;
import com.agentic.trading.kite.config.SyntheticFeedProperties;
import com.agentic.trading.kite.entity.RawTick;
import com.agentic.trading.kite.repository.RawTickRepository;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Generates synthetic tick + candle data when Kite is disabled and no other
 * live feed exists. Random-walk price per symbol persisted into raw_ticks so
 * the rest of the pipeline (candle aggregation, market data service, agents,
 * paper trading) gets a continuous feed for dry-run.
 *
 * Activates only when: trading.synthetic-feed.enabled=true AND kite.enabled=false.
 * Production use must disable this (set trading.synthetic-feed.enabled=false).
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class SyntheticTickGenerator {

    private static final List<String> DEFAULT_SYMBOLS = List.of(
        "TCS", "INFY", "WIPRO", "HCLTECH", "LTIM", "TECHM",
        "HDFCBANK", "ICICIBANK", "AXISBANK", "KOTAKBANK", "SBIN", "INDUSINDBK",
        "SUNPHARMA", "DIVISLAB", "DRREDDY", "CIPLA",
        "MARUTI", "TATAMOTORS", "EICHERMOT", "BAJAJ-AUTO", "HEROMOTOCO",
        "TATASTEEL", "JSWSTEEL", "HINDALCO",
        "RELIANCE", "ONGC", "BPCL",
        "HINDUNILVR", "ITC", "NESTLEIND", "BRITANNIA",
        "LT", "ULTRACEMCO");

    private static final List<String> DEFAULT_INDICES = List.of("NIFTY50");

    private final SyntheticFeedProperties syntheticProps;
    private final KiteProperties kiteProps;
    private final RawTickRepository rawTickRepository;
    private final CognitiveEventPublisher eventPublisher;
    private final RandomSource random;

    @Value("${trading.synthetic-feed.initial-price:1000.0}")
    private double initialPrice;

    private final Map<String, Double> lastPrice = new ConcurrentHashMap<>();
    private final Map<String, Long> instrumentTokens = new ConcurrentHashMap<>();
    private ScheduledExecutorService scheduler;

    @PostConstruct
    public void start() {
        if (kiteProps.isEnabled()) {
            log.info("[SYNTH] kite enabled, synthetic feed dormant");
            return;
        }
        if (!syntheticProps.isEnabled()) {
            log.info("[SYNTH] synthetic feed disabled");
            return;
        }

        List<String> symbols = syntheticProps.getSymbols() == null || syntheticProps.getSymbols().isEmpty()
            ? DEFAULT_SYMBOLS
            : syntheticProps.getSymbols();
        List<String> indices = syntheticProps.getIndices() == null || syntheticProps.getIndices().isEmpty()
            ? DEFAULT_INDICES
            : syntheticProps.getIndices();

        long token = 256_000L;
        for (String s : symbols)  { lastPrice.put(s, basePriceFor(s)); instrumentTokens.put(s, ++token); }
        for (String s : indices)  { lastPrice.put(s, basePriceFor(s)); instrumentTokens.put(s, ++token); }

        long intervalMs = Math.max(50L, (long) syntheticProps.getTickIntervalMs());

        scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "synthetic-tick-generator");
            t.setDaemon(true);
            return t;
        });
        scheduler.scheduleAtFixedRate(this::emitTick, 2_000, intervalMs, TimeUnit.MILLISECONDS);

        log.info("[SYNTH] synthetic feed armed: {} symbols + {} indices @ {}ms",
            symbols.size(), indices.size(), intervalMs);
    }

    @PreDestroy
    public void stop() {
        if (scheduler != null) scheduler.shutdownNow();
    }

    @Transactional
    protected void emitTick() {
        try {
            double vol = syntheticProps.getVolatilityPerTick();
            Instant now = Instant.now();
            for (Map.Entry<String, Double> e : lastPrice.entrySet()) {
                String symbol = e.getKey();
                double prev = e.getValue();
                double step = random.nextGaussian() * vol;
                double next = Math.max(1.0, prev * (1 + step));
                lastPrice.put(symbol, next);

                RawTick tick = RawTick.builder()
                    .instrumentToken(instrumentTokens.get(symbol))
                    .ts(now)
                    .symbol(symbol)
                    .lastPrice(next)
                    .lastQuantity(random.nextInt(50, 500))
                    .averagePrice(next)
                    .volume((long) random.nextInt(1000, 10_000))
                    .buyQuantity((long) random.nextInt(500, 5000))
                    .sellQuantity((long) random.nextInt(500, 5000))
                    .ohlcOpen(prev).ohlcHigh(Math.max(prev, next))
                    .ohlcLow(Math.min(prev, next)).ohlcClose(next)
                    .changePct((next - prev) / prev * 100)
                    .payload(null)
                    .build();
                rawTickRepository.save(tick);
            }

            if (random.nextInt(0, 100) == 0) {
                publishTickReceived(now);
            }
        } catch (Exception ex) {
            log.debug("[SYNTH] tick emit failed: {}", ex.getMessage());
        }
    }

    private void publishTickReceived(Instant ts) {
        try {
            Map<String, Object> payload = new HashMap<>();
            payload.put("ts", ts.toString());
            payload.put("synthetic", true);
            eventPublisher.publish(CognitiveEventType.TICK_RECEIVED, "SYNTHETIC", "MARKET",
                payload, "SyntheticTickGenerator", null);
        } catch (Exception ignore) {}
    }

    private double basePriceFor(String symbol) {
        return switch (symbol) {
            case "NIFTY50"     -> 24_500.0;
            case "RELIANCE"    -> 1450.0;
            case "TCS"         -> 4100.0;
            case "INFY"        -> 1850.0;
            case "HDFCBANK"    -> 1700.0;
            case "ICICIBANK"   -> 1250.0;
            case "MARUTI"      -> 11_800.0;
            case "SUNPHARMA"   -> 1800.0;
            case "TATAMOTORS"  -> 770.0;
            case "ONGC"        -> 280.0;
            case "ITC"         -> 470.0;
            case "LT"          -> 3700.0;
            case "TATASTEEL"   -> 145.0;
            case "JSWSTEEL"    -> 1010.0;
            case "HINDUNILVR"  -> 2450.0;
            case "AXISBANK"    -> 1180.0;
            case "KOTAKBANK"   -> 1750.0;
            case "SBIN"        -> 820.0;
            case "WIPRO"       -> 580.0;
            case "HCLTECH"     -> 1880.0;
            case "LTIM"        -> 5300.0;
            case "TECHM"       -> 1650.0;
            case "INDUSINDBK"  -> 970.0;
            case "DIVISLAB"    -> 5900.0;
            case "DRREDDY"     -> 1260.0;
            case "CIPLA"       -> 1490.0;
            case "EICHERMOT"   -> 5050.0;
            case "BAJAJ-AUTO"  -> 9100.0;
            case "HEROMOTOCO"  -> 4500.0;
            case "HINDALCO"    -> 700.0;
            case "BPCL"        -> 295.0;
            case "NESTLEIND"   -> 2240.0;
            case "BRITANNIA"   -> 4750.0;
            case "ULTRACEMCO"  -> 11_400.0;
            default            -> initialPrice;
        };
    }

    public Map<String, Double> snapshot() {
        return Map.copyOf(lastPrice);
    }

    @SuppressWarnings("unused")
    private UUID stableId(String symbol) { return UUID.nameUUIDFromBytes(symbol.getBytes()); }
}
