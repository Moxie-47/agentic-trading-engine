package com.agentic.trading.kite;

/**
 * Resolves a Kite instrument-token to a trading symbol (e.g. 738561 → "RELIANCE").
 *
 * Default implementation reads from {@code kite.instrument-token-symbols}. Returning
 * null indicates the token is unknown — callers should fall back to a token-string.
 */
public interface InstrumentSymbolResolver {
    String resolve(long instrumentToken);
}
