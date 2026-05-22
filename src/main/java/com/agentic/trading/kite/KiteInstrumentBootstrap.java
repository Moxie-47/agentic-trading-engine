package com.agentic.trading.kite;

import com.agentic.trading.beliefs.service.TickerBeliefSeederService;
import com.agentic.trading.kite.config.KiteProperties;
import com.zerodhatech.kiteconnect.KiteConnect;
import com.zerodhatech.models.Instrument;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.event.EventListener;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * On startup (after Kite session is available), fetches the full NSE instruments
 * list from Kite Connect, maps the tracked symbols to their instrument tokens,
 * and populates {@link KiteProperties#getInstrumentTokens()} +
 * {@link KiteProperties#getInstrumentTokenSymbols()} so the ticker can subscribe.
 *
 * Also triggers a reconnect of the ticker if tokens were empty at initial boot.
 */
@Component
@ConditionalOnProperty(name = "kite.enabled", havingValue = "true")
@RequiredArgsConstructor
@Slf4j
public class KiteInstrumentBootstrap {

    private final KiteProperties props;
    private final KiteSessionManager sessionManager;
    private final KiteTickerClient tickerClient;

    /** Symbols the system tracks (from TickerBeliefSeederService). */
    private static final Set<String> TRACKED_SYMBOLS = Set.of(
        "TCS", "INFY", "WIPRO", "HCLTECH", "LTIM", "TECHM",
        "HDFCBANK", "ICICIBANK", "AXISBANK", "KOTAKBANK", "SBIN", "INDUSINDBK",
        "SUNPHARMA", "DIVISLAB", "DRREDDY", "CIPLA",
        "MARUTI", "TATAMOTORS", "EICHERMOT", "BAJAJ-AUTO", "HEROMOTOCO",
        "TATASTEEL", "JSWSTEEL", "HINDALCO",
        "RELIANCE", "ONGC", "BPCL",
        "HINDUNILVR", "ITC", "NESTLEIND", "BRITANNIA",
        "LT", "ULTRACEMCO",
        "NTPC", "BHARTIARTL",
        "PERSISTENT", "COFORGE", "MPHASIS", "LTTS", "COLPAL", "IRCON"
    );

    @EventListener(ApplicationReadyEvent.class)
    public void bootstrap() {
        if (!props.isEnabled()) return;

        Optional<String> token = sessionManager.activeAccessToken();
        if (token.isEmpty()) {
            log.warn("[KITE_INSTRUMENTS] no active session; instrument lookup deferred to OAuth flow");
            return;
        }

        try {
            KiteConnect kc = new KiteConnect(props.getApiKey(), false);
            kc.setAccessToken(token.get());

            log.info("[KITE_INSTRUMENTS] fetching NSE instruments...");
            List<Instrument> instruments = kc.getInstruments("NSE");
            log.info("[KITE_INSTRUMENTS] fetched {} NSE instruments", instruments.size());

            List<Long> tokens = new ArrayList<>();
            Map<Long, String> tokenToSymbol = new HashMap<>();

            for (Instrument inst : instruments) {
                if (TRACKED_SYMBOLS.contains(inst.tradingsymbol)
                        && "EQ".equals(inst.instrument_type)) {
                    tokens.add(inst.instrument_token);
                    tokenToSymbol.put(inst.instrument_token, inst.tradingsymbol);
                }
            }

            if (tokens.isEmpty()) {
                log.warn("[KITE_INSTRUMENTS] no matching instruments found for tracked symbols");
                return;
            }

            props.setInstrumentTokens(tokens);
            props.setInstrumentTokenSymbols(tokenToSymbol);
            log.info("[KITE_INSTRUMENTS] resolved {} instrument tokens: {}",
                tokens.size(), tokenToSymbol);

            // Reconnect ticker now that tokens are populated
            tickerClient.reconnect();

        } catch (Throwable e) {
            log.error("[KITE_INSTRUMENTS] failed to fetch instruments: {}", e.getMessage());
        }
    }

    /** Called after OAuth exchange to retry instrument bootstrap. */
    @EventListener(KiteSessionAcquiredEvent.class)
    public void onSessionAcquired(KiteSessionAcquiredEvent event) {
        if (props.getInstrumentTokens() == null || props.getInstrumentTokens().isEmpty()) {
            log.info("[KITE_INSTRUMENTS] session acquired, bootstrapping instruments...");
            bootstrap();
        } else {
            log.info("[KITE_INSTRUMENTS] session acquired, reconnecting ticker with new token...");
            tickerClient.reconnect();
        }
    }
}
