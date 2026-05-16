package com.agentic.trading.controller;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

/**
 * Light wrapper around the STOMP broker. Real per-topic broadcasting is done
 * by services (Phase 2+) via SimpMessagingTemplate. This component just logs
 * connection events for observability.
 */
@Component
@Slf4j
public class TradingWebSocketHandler {

    @EventListener
    public void onConnect(SessionConnectedEvent event) {
        log.debug("[WS] client connected: {}", event.getMessage().getHeaders());
    }

    @EventListener
    public void onDisconnect(SessionDisconnectEvent event) {
        log.debug("[WS] client disconnected: session={}", event.getSessionId());
    }
}
