package com.agentic.trading.kite;

import com.agentic.trading.kite.entity.KiteSession;

/** Fired when KiteSessionManager successfully exchanges a request_token for an access_token. */
public record KiteSessionAcquiredEvent(KiteSession session) {}
