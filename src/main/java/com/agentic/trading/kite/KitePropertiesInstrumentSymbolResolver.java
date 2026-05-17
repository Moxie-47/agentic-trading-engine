package com.agentic.trading.kite;

import com.agentic.trading.kite.config.KiteProperties;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class KitePropertiesInstrumentSymbolResolver implements InstrumentSymbolResolver {

    private final KiteProperties props;

    @Override
    public String resolve(long instrumentToken) {
        return props.getInstrumentTokenSymbols().get(instrumentToken);
    }
}
