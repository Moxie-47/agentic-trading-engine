package com.agentic.trading.controller;

import org.junit.jupiter.api.Test;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageHeaders;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Lightweight smoke test for the websocket handler. The handler only logs;
 * the real broadcasting is covered in integration tests of the producing
 * services. These tests assert it does not throw for the event types it
 * handles.
 */
class TradingWebSocketHandlerTest {

    private final TradingWebSocketHandler handler = new TradingWebSocketHandler();

    @Test
    void onConnect_doesNotThrow() {
        Map<String, Object> headers = new HashMap<>();
        headers.put("simpSessionId", "abc");
        Message<byte[]> msg = MessageBuilder.createMessage(new byte[0], new MessageHeaders(headers));
        handler.onConnect(new SessionConnectedEvent(this, msg));
    }

    @Test
    void onDisconnect_doesNotThrow() {
        Map<String, Object> headers = new HashMap<>();
        headers.put("simpSessionId", "sess-1");
        Message<byte[]> msg = MessageBuilder.createMessage(new byte[0], new MessageHeaders(headers));
        handler.onDisconnect(new SessionDisconnectEvent(this, msg, "sess-1",
            org.springframework.web.socket.CloseStatus.NORMAL));
    }
}
