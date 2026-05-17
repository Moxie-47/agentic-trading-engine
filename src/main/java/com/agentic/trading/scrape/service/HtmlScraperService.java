package com.agentic.trading.scrape.service;

import com.agentic.trading.scrape.dto.ScrapedArticle;
import com.agentic.trading.util.DomainRateLimiter;
import com.agentic.trading.util.InsecureSsl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Downloads and extracts the main article text using Jsoup. Respects per-
 * domain politeness via {@link DomainRateLimiter}. Skips paywalled and
 * too-short bodies.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class HtmlScraperService {

    private final PaywallDetector paywallDetector;
    private final DomainRateLimiter domainRateLimiter;

    private static final int TIMEOUT_MS = 12000;
    private static final String USER_AGENT =
        "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Safari/537.36";

    public Optional<ScrapedArticle> scrape(String url) {
        if (url == null || url.isBlank()) return Optional.empty();
        try {
            String host = URI.create(url).getHost();
            domainRateLimiter.acquireFor(host);

            Document doc = Jsoup.connect(url)
                .userAgent(USER_AGENT)
                .header("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                .header("Accept-Language", "en-US,en;q=0.9")
                .referrer("https://www.google.com/")
                .timeout(TIMEOUT_MS)
                .followRedirects(true)
                .sslSocketFactory(InsecureSsl.factory())
                .get();

            if (paywallDetector.isPaywalled(doc, url)) {
                log.debug("[SCRAPE] paywall: {}", url);
                return Optional.empty();
            }

            String title = extractTitle(doc);
            String body = extractBody(doc);
            String publishedAt = extractPublishedDate(doc);

            if (body.length() < 100) {
                log.debug("[SCRAPE] body too short ({}): {}", body.length(), url);
                return Optional.empty();
            }

            return Optional.of(ScrapedArticle.builder()
                .url(url)
                .title(title)
                .body(body)
                .publishedAt(publishedAt)
                .wordCount(body.split("\\s+").length)
                .build());
        } catch (Exception e) {
            log.warn("[SCRAPE] failed {}: {}", url, e.getMessage());
            return Optional.empty();
        }
    }

    private String extractTitle(Document doc) {
        String og = doc.select("meta[property=og:title]").attr("content");
        if (og != null && !og.isBlank()) return og;
        Element h1 = doc.select("article h1, .article-title, .entry-title").first();
        if (h1 != null) return h1.text();
        return doc.title();
    }

    private String extractBody(Document doc) {
        doc.select("script, style, nav, header, footer, .advertisement, .sidebar, .related-articles, .comments, .social-share").remove();
        String[] selectors = {
            "article", ".article-body", ".story-content",
            ".content-area", ".entry-content", ".post-content",
            "[itemprop=articleBody]", ".article__body"
        };
        for (String selector : selectors) {
            Elements el = doc.select(selector);
            if (!el.isEmpty() && el.text().length() > 200) return el.text();
        }
        return doc.select("p").stream()
            .map(Element::text)
            .filter(t -> t.length() > 50)
            .collect(Collectors.joining(" "));
    }

    private String extractPublishedDate(Document doc) {
        String date = doc.select("meta[property=article:published_time]").attr("content");
        if (date == null || date.isBlank()) {
            date = doc.select("time[datetime]").attr("datetime");
        }
        return date;
    }
}
