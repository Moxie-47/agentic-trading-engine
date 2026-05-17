package com.agentic.trading.kite;

import com.agentic.trading.kite.config.KiteProperties;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

/** Bug 2 regression — KitePropertiesInstrumentSymbolResolver reads the configured map. */
class KitePropertiesInstrumentSymbolResolverTest {

    @Test
    void resolve_returnsConfiguredSymbol() {
        KiteProperties props = new KiteProperties();
        props.setInstrumentTokenSymbols(Map.of(738561L, "RELIANCE", 408065L, "INFY"));
        KitePropertiesInstrumentSymbolResolver r = new KitePropertiesInstrumentSymbolResolver(props);

        assertThat(r.resolve(738561L)).isEqualTo("RELIANCE");
        assertThat(r.resolve(408065L)).isEqualTo("INFY");
    }

    @Test
    void resolve_returnsNullWhenTokenUnmapped() {
        KiteProperties props = new KiteProperties();
        props.setInstrumentTokenSymbols(Map.of(738561L, "RELIANCE"));
        KitePropertiesInstrumentSymbolResolver r = new KitePropertiesInstrumentSymbolResolver(props);

        assertThat(r.resolve(999_999L)).isNull();
    }

    @Test
    void resolve_handlesEmptyMap() {
        KiteProperties props = new KiteProperties();
        KitePropertiesInstrumentSymbolResolver r = new KitePropertiesInstrumentSymbolResolver(props);

        assertThat(r.resolve(123L)).isNull();
    }
}
