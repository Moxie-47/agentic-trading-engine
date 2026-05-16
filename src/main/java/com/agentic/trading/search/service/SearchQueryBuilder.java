package com.agentic.trading.search.service;

import org.springframework.stereotype.Service;

@Service
public class SearchQueryBuilder {

    public String forTicker(String symbol) {
        return symbol + " NSE stock news today";
    }

    public String forSector(String sector) {
        return "India " + sector + " sector news " + java.time.LocalDate.now();
    }

    public String forRegime(String regime) {
        return "India NIFTY 50 " + regime.toLowerCase() + " " + java.time.LocalDate.now();
    }
}
