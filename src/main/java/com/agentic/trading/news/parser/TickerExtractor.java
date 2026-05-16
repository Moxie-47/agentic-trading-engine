package com.agentic.trading.news.parser;

import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Extracts NSE/BSE ticker symbols from text. Uses a static NIFTY-50 dictionary
 * + well-known company-name aliases. Phase 14 LLM extraction layers on top.
 */
@Service
public class TickerExtractor {

    private static final Set<String> KNOWN_SYMBOLS = Set.of(
        "RELIANCE","TCS","HDFCBANK","INFY","ICICIBANK",
        "HINDUNILVR","ITC","SBIN","BAJFINANCE","BHARTIARTL",
        "KOTAKBANK","AXISBANK","LT","HCLTECH","WIPRO",
        "ASIANPAINT","MARUTI","SUNPHARMA","TITAN","ULTRACEMCO",
        "ADANIENT","ADANIPORTS","ONGC","NTPC","POWERGRID",
        "TATAMOTORS","TATASTEEL","TECHM","NESTLEIND","COALINDIA",
        "JSWSTEEL","M&M","BAJAJFINSV","DIVISLAB","DRREDDY",
        "EICHERMOT","GRASIM","HEROMOTOCO","INDUSINDBK","BPCL",
        "BRITANNIA","CIPLA","HDFCLIFE","SBILIFE","UPL",
        "APOLLOHOSP","BAJAJ-AUTO","HINDALCO","TATACONSUM","LTIM"
    );

    private static final Map<String, String> NAME_TO_TICKER = Map.ofEntries(
        Map.entry("reliance industries", "RELIANCE"),
        Map.entry("tata consultancy", "TCS"),
        Map.entry("infosys", "INFY"),
        Map.entry("hdfc bank", "HDFCBANK"),
        Map.entry("icici bank", "ICICIBANK"),
        Map.entry("bharti airtel", "BHARTIARTL"),
        Map.entry("wipro", "WIPRO"),
        Map.entry("hcl technologies", "HCLTECH"),
        Map.entry("kotak mahindra", "KOTAKBANK"),
        Map.entry("axis bank", "AXISBANK"),
        Map.entry("state bank of india", "SBIN"),
        Map.entry("maruti suzuki", "MARUTI"),
        Map.entry("tata motors", "TATAMOTORS"),
        Map.entry("tata steel", "TATASTEEL"),
        Map.entry("sun pharma", "SUNPHARMA")
    );

    private static final Pattern TOKEN = Pattern.compile("(?:NSE:|BSE:)?\\b([A-Z]{3,15})\\b");

    public List<String> extract(String text) {
        if (text == null || text.isEmpty()) return List.of();
        String lower = text.toLowerCase();
        Set<String> found = new LinkedHashSet<>();
        NAME_TO_TICKER.forEach((name, ticker) -> { if (lower.contains(name)) found.add(ticker); });
        Matcher m = TOKEN.matcher(text);
        while (m.find()) {
            String c = m.group(1);
            if (KNOWN_SYMBOLS.contains(c)) found.add(c);
        }
        return new ArrayList<>(found);
    }
}
