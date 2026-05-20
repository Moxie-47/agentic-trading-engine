package com.agentic.trading.kite;

import com.agentic.trading.kite.config.KiteProperties;
import com.agentic.trading.kite.entity.RawTick;
import com.agentic.trading.kite.repository.RawTickRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zerodhatech.models.Tick;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

/**
 * Bug 2 — KiteTickerClient previously used an empty in-method symbolIndex(),
 * causing every persisted RawTick.symbol to be String.valueOf(token). Now
 * resolved via {@link InstrumentSymbolResolver}.
 */
class KiteTickerClientUnitTest {

    private KiteProperties props;
    private KiteSessionManager session;
    private RawTickRepository rawTickRepo;
    private ObjectMapper mapper;
    private KitePropertiesInstrumentSymbolResolver resolver;
    private KiteTickerClient client;

    @BeforeEach
    void setUp() {
        props = new KiteProperties();
        props.setInstrumentTokenSymbols(Map.of(738561L, "RELIANCE", 408065L, "INFY"));
        session = mock(KiteSessionManager.class);
        rawTickRepo = mock(RawTickRepository.class);
        mapper = new ObjectMapper();
        resolver = new KitePropertiesInstrumentSymbolResolver(props);
        client = new KiteTickerClient(props, session, rawTickRepo, mapper, resolver, new TickerFeedGuard());
    }

    @Test
    void persist_resolvesSymbolFromConfiguredMap() throws Exception {
        Tick t = new Tick();
        t.setInstrumentToken(738561L);
        t.setLastTradedPrice(2_500.50);
        t.setLastTradedQuantity(100);

        invokePersist(client, t);

        ArgumentCaptor<RawTick> captor = ArgumentCaptor.forClass(RawTick.class);
        verify(rawTickRepo).save(captor.capture());
        assertThat(captor.getValue().getSymbol()).isEqualTo("RELIANCE");
        assertThat(captor.getValue().getInstrumentToken()).isEqualTo(738561L);
        assertThat(captor.getValue().getLastPrice()).isEqualTo(2_500.50);
    }

    @Test
    void persist_fallsBackToTokenStringWhenSymbolUnknown() throws Exception {
        Tick t = new Tick();
        t.setInstrumentToken(999_999L);
        t.setLastTradedPrice(100.0);
        t.setLastTradedQuantity(1);

        invokePersist(client, t);

        ArgumentCaptor<RawTick> captor = ArgumentCaptor.forClass(RawTick.class);
        verify(rawTickRepo).save(captor.capture());
        assertThat(captor.getValue().getSymbol()).isEqualTo("999999");
    }

    private static void invokePersist(KiteTickerClient c, Tick t) throws Exception {
        ArrayList<Tick> ticks = new ArrayList<>();
        ticks.add(t);
        Method m = KiteTickerClient.class.getDeclaredMethod("persist", ArrayList.class);
        m.setAccessible(true);
        m.invoke(c, ticks);
    }
}
