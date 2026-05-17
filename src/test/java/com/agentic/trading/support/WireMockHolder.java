package com.agentic.trading.support;

import com.github.tomakehurst.wiremock.WireMockServer;

import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;

/**
 * Shared WireMock server for stubbing outbound HTTP (SearXNG default stub,
 * RSS feeds, scraping targets). One instance per JVM. Tests reset stubs in
 * setup, not the server itself.
 */
public final class WireMockHolder {

    private static volatile WireMockServer server;

    private WireMockHolder() {}

    public static synchronized WireMockServer get() {
        if (server == null) {
            server = new WireMockServer(wireMockConfig().dynamicPort());
            server.start();
            Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
        }
        return server;
    }

    public static String baseUrl() {
        return get().baseUrl();
    }
}
