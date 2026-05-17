package com.agentic.trading.news.scheduler;

import com.agentic.trading.ai.orchestration.AiOrchestrationService;
import com.agentic.trading.constant.WebSocketTopics;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.eventsourcing.publisher.CognitiveEventPublisher;
import com.agentic.trading.news.dto.RssEntry;
import com.agentic.trading.news.entity.NewsArticle;
import com.agentic.trading.news.normalization.ContentNormalizer;
import com.agentic.trading.news.parser.EventTypeParser;
import com.agentic.trading.news.parser.SectorExtractor;
import com.agentic.trading.news.parser.SentimentParser;
import com.agentic.trading.news.parser.TickerExtractor;
import com.agentic.trading.news.repository.NewsArticleRepository;
import com.agentic.trading.news.service.NewsDeduplicationService;
import com.agentic.trading.news.service.NewsIngestionService;
import com.agentic.trading.news.service.NewsRelevanceService;
import com.agentic.trading.news.service.NewsToBeliefBridge;
import com.agentic.trading.scrape.dto.ScrapedArticle;
import com.agentic.trading.scrape.service.HtmlScraperService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.Executors;

/**
 * Runs the full RSS → scrape → analyze → believe loop every 2 minutes.
 * Uses a virtual-thread executor for parallel per-article processing so a
 * slow domain can't stall the cycle.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class NewsRefreshScheduler {

    private final NewsIngestionService ingestionService;
    private final HtmlScraperService scraperService;
    private final NewsDeduplicationService deduplicationService;
    private final TickerExtractor tickerExtractor;
    private final SectorExtractor sectorExtractor;
    private final SentimentParser sentimentParser;
    private final EventTypeParser eventTypeParser;
    private final ContentNormalizer normalizer;
    private final NewsRelevanceService relevanceService;
    private final NewsArticleRepository articleRepository;
    private final NewsToBeliefBridge beliefBridge;
    private final CognitiveEventPublisher eventPublisher;
    private final SimpMessagingTemplate broker;
    private final AiOrchestrationService aiOrchestrationService;

    @Scheduled(fixedRateString = "${trading.news.fetch-interval-seconds:120}000",
               initialDelay = 30000)
    public void refresh() {
        List<RssEntry> entries;
        try {
            entries = ingestionService.fetchAllRssEntries();
        } catch (Exception e) {
            log.warn("[NEWS] RSS aggregation error: {}", e.getMessage());
            return;
        }
        if (entries.isEmpty()) {
            log.debug("[NEWS] no RSS entries fetched this cycle");
            return;
        }
        log.info("[NEWS] cycle: {} RSS entries", entries.size());
        var exec = Executors.newVirtualThreadPerTaskExecutor();
        try {
            for (RssEntry e : entries) {
                exec.submit(() -> {
                    try { processEntry(e); }
                    catch (Exception ex) { log.warn("[NEWS] entry err {}: {}", e.getUrl(), ex.getMessage()); }
                });
            }
        } finally {
            exec.shutdown();
        }
    }

    private void processEntry(RssEntry entry) {
        if (deduplicationService.isDuplicateByUrl(entry.getUrl())) return;

        Optional<ScrapedArticle> scraped = scraperService.scrape(entry.getUrl());
        String content = scraped.map(ScrapedArticle::getBody).orElse(null);
        if (content == null || content.length() < 100) {
            // Fallback: use title + RSS description when scrape fails (403/paywall)
            String desc = entry.getDescription() != null ? entry.getDescription() : "";
            content = entry.getTitle() + ". " + desc;
        }
        if (content.length() < 40) return;

        String normalized = normalizer.normalize(content);
        String hash = deduplicationService.sha256(normalized);
        if (deduplicationService.isDuplicateByHash(hash)) return;

        List<String> tickers = tickerExtractor.extract(normalized + " " + entry.getTitle());
        List<String> sectors = sectorExtractor.extract(normalized + " " + entry.getTitle());
        double sentiment = sentimentParser.parse(normalized);
        String eventType = eventTypeParser.parse(normalized);
        double relevance = relevanceService.compute(tickers, sectors, entry.getTitle(), normalized);

        NewsArticle article = NewsArticle.builder()
            .sourceName(entry.getSourceName())
            .title(normalizer.title(entry.getTitle()))
            .content(normalized)
            .url(entry.getUrl())
            .contentHash(hash)
            .publishedAt(entry.getPublishedAt())
            .tickersMentioned(tickers.toArray(new String[0]))
            .sectorsMentioned(sectors.toArray(new String[0]))
            .sentimentScore(sentiment)
            .relevanceScore(relevance)
            .eventType(eventType)
            .isProcessed(true)
            .build();
        articleRepository.save(article);

        UUID cognitiveId = eventPublisher.publish(
            CognitiveEventType.NEWS_INGESTED,
            article.getId().toString(), "NEWS",
            Map.of("title", entry.getTitle(),
                   "tickers", tickers,
                   "sectors", sectors,
                   "sentiment", sentiment,
                   "source", entry.getSourceName()),
            "NewsRefreshScheduler", null
        ).getId();

        if (Math.abs(sentiment) > 0.1) {
            beliefBridge.processSentimentToBeliefs(article, cognitiveId);
        }

        aiOrchestrationService.extractIfEligible(article, cognitiveId);

        if (relevance > 0.7) {
            try {
                broker.convertAndSend(WebSocketTopics.NEWS, Map.of(
                    "title", article.getTitle(),
                    "url", article.getUrl(),
                    "source", article.getSourceName(),
                    "sentiment", sentiment,
                    "relevance", relevance,
                    "tickers", tickers
                ));
            } catch (Exception ws) { log.warn("[WS] news push failed: {}", ws.getMessage()); }
        }
    }
}
