package com.agentic.trading.scrape.service;

import org.jsoup.nodes.Document;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PaywallDetector {

    private static final List<String> PAYWALL_SIGNALS = List.of(
        "subscribe to continue", "subscribe now to read",
        "premium article", "this content is for subscribers",
        "login to read", "register to read", "paywall"
    );

    private static final List<String> PAYWALL_CSS_SELECTORS = List.of(
        ".paywall", ".subscription-wall", ".premium-content",
        ".subscribe-overlay", "[class*=paywall]", "[id*=paywall]"
    );

    public boolean isPaywalled(Document doc, String url) {
        if (doc.body() == null) return false;
        String bodyText = doc.body().text().toLowerCase();
        for (String signal : PAYWALL_SIGNALS) {
            if (bodyText.contains(signal)) return true;
        }
        for (String selector : PAYWALL_CSS_SELECTORS) {
            if (!doc.select(selector).isEmpty()) return true;
        }
        if (bodyText.length() < 300 && !url.contains("rbi.org") && !url.contains("nseindia")) {
            return true;
        }
        return false;
    }
}
