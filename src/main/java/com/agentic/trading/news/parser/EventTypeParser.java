package com.agentic.trading.news.parser;

import org.springframework.stereotype.Service;

@Service
public class EventTypeParser {

    public String parse(String content) {
        if (content == null) return "COMPANY_NEWS";
        String lower = content.toLowerCase();
        if (lower.contains("earnings") || lower.contains("results") || lower.contains("quarterly")) return "EARNINGS";
        if (lower.contains("policy") || lower.contains("rbi") || lower.contains("monetary policy")) return "POLICY";
        if (lower.contains("regulator") || lower.contains("sebi") || lower.contains("compliance")) return "REGULATORY";
        if (lower.contains("inflation") || lower.contains("gdp") || lower.contains("imf") || lower.contains("fed")) return "MACRO";
        if (lower.contains("global market") || lower.contains("dow jones") || lower.contains("nasdaq")) return "GLOBAL";
        if (lower.contains("sector")) return "SECTOR_NEWS";
        return "COMPANY_NEWS";
    }
}
