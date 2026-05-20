package com.agentic.trading.kite;

import com.agentic.trading.kite.config.KiteProperties;
import com.agentic.trading.kite.entity.RawTick;
import com.agentic.trading.kite.repository.RawTickRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zerodhatech.models.Tick;
import com.zerodhatech.ticker.KiteTicker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Date;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Additional unit tests for KiteTickerClient beyond the bug-2 regression.
 * Exercises persist() edge cases (null timestamp, nullIfZero) and the
 * resolveMode() private helper via reflection.
 */
class KiteTickerClientExtraUnitTest {

    private KiteProperties props;
    private KiteSessionManager session;
    private RawTickRepository rawTickRepo;
    private ObjectMapper mapper;
    private InstrumentSymbolResolver resolver;
    private KiteTickerClient client;

    @BeforeEach
    void setUp() {
        props = new KiteProperties();
        props.setInstrumentTokenSymbols(Map.of(738561L, "RELIANCE"));
        session = mock(KiteSessionManager.class);
        rawTickRepo = mock(RawTickRepository.class);
        mapper = new ObjectMapper();
        resolver = new KitePropertiesInstrumentSymbolResolver(props);
        client = new KiteTickerClient(props, session, rawTickRepo, mapper, resolver, new TickerFeedGuard());
    }

    @Test
    void persist_skipsNullList() throws Exception {
        invokePersist(client, null);
        verifyNoInteractions(rawTickRepo);
    }

    @Test
    void persist_skipsEmptyList() throws Exception {
        invokePersist(client, new ArrayList<>());
        verifyNoInteractions(rawTickRepo);
    }

    @Test
    void persist_useTickTimestampWhenPresent() throws Exception {
        Tick t = new Tick();
        t.setInstrumentToken(738561L);
        t.setLastTradedPrice(100.0);
        t.setLastTradedQuantity(1);
        Date when = Date.from(java.time.Instant.parse("2025-01-01T10:00:00Z"));
        t.setTickTimestamp(when);

        ArrayList<Tick> list = new ArrayList<>();
        list.add(t);
        invokePersist(client, list);

        ArgumentCaptor<RawTick> captor = ArgumentCaptor.forClass(RawTick.class);
        verify(rawTickRepo).save(captor.capture());
        assertThat(captor.getValue().getTs()).isEqualTo(when.toInstant());
    }

    @Test
    void persist_fallsBackToNowWhenTickTimestampNull() throws Exception {
        Tick t = new Tick();
        t.setInstrumentToken(738561L);
        t.setLastTradedPrice(100.0);
        t.setLastTradedQuantity(1);
        // no setTickTimestamp

        java.time.Instant before = java.time.Instant.now();
        ArrayList<Tick> list = new ArrayList<>();
        list.add(t);
        invokePersist(client, list);
        java.time.Instant after = java.time.Instant.now();

        ArgumentCaptor<RawTick> captor = ArgumentCaptor.forClass(RawTick.class);
        verify(rawTickRepo).save(captor.capture());
        java.time.Instant persisted = captor.getValue().getTs();
        assertThat(persisted).isBetween(before.minusSeconds(1), after.plusSeconds(1));
    }

    @Test
    void persist_nullIfZeroFieldsAreNullForZeroValues() throws Exception {
        // Default Tick has zero for many numeric fields. Verify they map to null in RawTick.
        Tick t = new Tick();
        t.setInstrumentToken(738561L);
        t.setLastTradedPrice(50.0);
        t.setLastTradedQuantity(1);
        // averagePrice / openPrice / highPrice / lowPrice / closePrice = 0.0 (default)

        ArrayList<Tick> list = new ArrayList<>();
        list.add(t);
        invokePersist(client, list);

        ArgumentCaptor<RawTick> captor = ArgumentCaptor.forClass(RawTick.class);
        verify(rawTickRepo).save(captor.capture());
        RawTick saved = captor.getValue();
        assertThat(saved.getAveragePrice()).isNull();
        assertThat(saved.getOhlcOpen()).isNull();
        assertThat(saved.getOhlcHigh()).isNull();
        assertThat(saved.getOhlcLow()).isNull();
        assertThat(saved.getOhlcClose()).isNull();
        assertThat(saved.getLastPrice()).isEqualTo(50.0);
    }

    @Test
    void resolveMode_defaultIsFullMode() throws Exception {
        Method m = KiteTickerClient.class.getDeclaredMethod("resolveMode", String.class);
        m.setAccessible(true);

        assertThat((String) m.invoke(client, (Object) null)).isEqualTo(KiteTicker.modeFull);
        assertThat((String) m.invoke(client, "modeFull")).isEqualTo(KiteTicker.modeFull);
        assertThat((String) m.invoke(client, "garbage")).isEqualTo(KiteTicker.modeFull);
    }

    @Test
    void resolveMode_acceptsLtpAndQuoteAliases() throws Exception {
        Method m = KiteTickerClient.class.getDeclaredMethod("resolveMode", String.class);
        m.setAccessible(true);

        assertThat((String) m.invoke(client, "ltp")).isEqualTo(KiteTicker.modeLTP);
        assertThat((String) m.invoke(client, "modeLtp")).isEqualTo(KiteTicker.modeLTP);
        assertThat((String) m.invoke(client, "quote")).isEqualTo(KiteTicker.modeQuote);
        assertThat((String) m.invoke(client, "modeQuote")).isEqualTo(KiteTicker.modeQuote);
        assertThat((String) m.invoke(client, "MODEQUOTE")).isEqualTo(KiteTicker.modeQuote);
    }

    @Test
    void nullIfZero_returnsNullForZero_andValueOtherwise() throws Exception {
        Method m = KiteTickerClient.class.getDeclaredMethod("nullIfZero", double.class);
        m.setAccessible(true);

        assertThat(m.invoke(client, 0.0)).isNull();
        assertThat(m.invoke(client, 1.0)).isEqualTo(1.0);
        assertThat(m.invoke(client, -2.5)).isEqualTo(-2.5);
    }

    private static void invokePersist(KiteTickerClient c, ArrayList<Tick> ticks) throws Exception {
        Method m = KiteTickerClient.class.getDeclaredMethod("persist", ArrayList.class);
        m.setAccessible(true);
        m.invoke(c, ticks);
    }
}
