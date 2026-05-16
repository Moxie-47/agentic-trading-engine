package com.agentic.trading.news.normalization;

import org.springframework.stereotype.Service;

/**
 * Collapses whitespace and trims overly long content (DB column safety).
 */
@Service
public class ContentNormalizer {

    private static final int MAX_CONTENT_CHARS = 20000;

    public String normalize(String content) {
        if (content == null) return "";
        String trimmed = content.replaceAll("\\s+", " ").trim();
        return trimmed.length() > MAX_CONTENT_CHARS
            ? trimmed.substring(0, MAX_CONTENT_CHARS)
            : trimmed;
    }

    public String title(String title) {
        if (title == null) return "";
        String t = title.replaceAll("\\s+", " ").trim();
        return t.length() > 480 ? t.substring(0, 480) : t;
    }
}
