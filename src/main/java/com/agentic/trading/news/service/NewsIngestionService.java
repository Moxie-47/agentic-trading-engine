package com.agentic.trading.news.service;

import com.agentic.trading.news.dto.RssEntry;
import com.agentic.trading.news.entity.NewsSource;
import com.agentic.trading.news.repository.NewsSourceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Fetches RSS feeds via Jsoup XML parser. Avoids the rome library to keep
 * the deps minimal (RSS payloads are tiny + simple).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NewsIngestionService {

    private final NewsSourceRepository sourceRepository;

    private static final int TIMEOUT_MS = 8000;
    private static final String USER_AGENT =
        "Mozilla/5.0 (compatible; AgenticTradingBot/0.1; +http://localhost)";

    public List<RssEntry> fetchAllRssEntries() {
        List<NewsSource> sources = sourceRepository.findByIsActiveTrue();
        List<RssEntry> all = new ArrayList<>();
        for (NewsSource src : sources) {
            if (!"RSS".equalsIgnoreCase(src.getSourceType())) continue;
            try {
                all.addAll(fetchRss(src));
            } catch (Exception e) {
                log.warn("[NEWS] RSS fetch failed for {}: {}", src.getSourceName(), e.getMessage());
            }
        }
        return all;
    }

    public List<RssEntry> fetchRss(NewsSource source) throws Exception {
        if (source.getRssUrl() == null || source.getRssUrl().isBlank()) return List.of();
        Document doc = Jsoup.connect(source.getRssUrl())
            .userAgent(USER_AGENT)
            .timeout(TIMEOUT_MS)
            .ignoreContentType(true)
            .parser(org.jsoup.parser.Parser.xmlParser())
            .get();

        Elements items = doc.select("item");
        List<RssEntry> out = new ArrayList<>(items.size());
        for (Element item : items) {
            String title = textOf(item, "title");
            String link = textOf(item, "link");
            String description = textOf(item, "description");
            String pubDate = textOf(item, "pubDate");
            if (link == null || link.isBlank() || title == null || title.isBlank()) continue;
            out.add(RssEntry.builder()
                .sourceName(source.getSourceName())
                .title(title)
                .url(link)
                .description(description)
                .publishedAt(parseDate(pubDate))
                .build());
        }
        return out;
    }

    private String textOf(Element parent, String tag) {
        Element el = parent.selectFirst(tag);
        return el == null ? null : el.text();
    }

    private Instant parseDate(String pubDate) {
        if (pubDate == null || pubDate.isBlank()) return Instant.now();
        try {
            return ZonedDateTime.parse(pubDate, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();
        } catch (Exception e) {
            return Instant.now();
        }
    }
}
