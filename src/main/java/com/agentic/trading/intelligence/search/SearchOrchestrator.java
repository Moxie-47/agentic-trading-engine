package com.agentic.trading.intelligence.search;

import com.agentic.trading.constant.WebSocketTopics;
import com.agentic.trading.eventsourcing.entity.CognitiveEventType;
import com.agentic.trading.eventsourcing.publisher.CognitiveEventPublisher;
import com.agentic.trading.intelligence.entity.SearchResult;
import com.agentic.trading.intelligence.entity.SearchSession;
import com.agentic.trading.intelligence.relevance.NoiseFilter;
import com.agentic.trading.intelligence.relevance.RelevanceScorer;
import com.agentic.trading.intelligence.relevance.SourceCredibilityEngine;
import com.agentic.trading.intelligence.repository.SearchResultRepository;
import com.agentic.trading.intelligence.repository.SearchSessionRepository;
import com.agentic.trading.news.entity.NewsArticle;
import com.agentic.trading.news.parser.SentimentParser;
import com.agentic.trading.news.parser.TickerExtractor;
import com.agentic.trading.news.service.NewsToBeliefBridge;
import com.agentic.trading.scrape.service.HtmlScraperService;
import com.agentic.trading.search.client.SearXNGClient;
import com.agentic.trading.search.dto.SearXNGResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Wraps the full SearXNG -> scrape -> sentiment -> belief mutation loop.
 *
 * NOTE: this class cannot import com.agentic.trading.beliefs.entity.NewsArticle
 * (no such class); we import the news-package NewsArticle directly.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SearchOrchestrator {

    private final SearXNGClient searxngClient;
    private final HtmlScraperService scraperService;
    private final SourceCredibilityEngine credibilityEngine;
    private final RelevanceScorer relevanceScorer;
    private final NoiseFilter noiseFilter;
    private final TickerExtractor tickerExtractor;
    private final SentimentParser sentimentParser;
    private final NewsToBeliefBridge beliefBridge;
    private final SearchSessionRepository sessionRepository;
    private final SearchResultRepository resultRepository;
    private final CognitiveEventPublisher eventPublisher;
    private final SimpMessagingTemplate broker;

    public SearchSession triggerSearch(String triggerType, String context, List<String> queries) {
        long startMs = System.currentTimeMillis();
        String primary = queries.isEmpty() ? context : queries.get(0);

        eventPublisher.publish(CognitiveEventType.SEARCH_TRIGGERED,
            context, "INTELLIGENCE",
            Map.of("triggerType", triggerType, "queries", queries),
            "SearchOrchestrator", null);

        List<SearXNGResult> all = queries.parallelStream()
            .flatMap(q -> searxngClient.search(q, "news").stream())
            .distinct()
            .toList();

        SearchSession session = SearchSession.builder()
            .triggerType(triggerType)
            .triggerContext(context)
            .queryUsed(primary)
            .resultsCount(all.size())
            .usefulResults(0)
            .beliefMutationsCaused(0)
            .build();
        sessionRepository.save(session);

        int useful = 0;
        int mutations = 0;

        List<SearXNGResult> filtered = all.stream()
            .filter(r -> credibilityEngine.score(r.getUrl()) > 0.4)
            .filter(r -> !noiseFilter.isNoise(r.getTitle()))
            .sorted(Comparator.comparingDouble(r -> -credibilityEngine.score(r.getUrl())))
            .limit(5)
            .toList();

        for (SearXNGResult r : filtered) {
            var scraped = scraperService.scrape(r.getUrl());
            if (scraped.isEmpty()) continue;
            String body = scraped.get().getBody();
            List<String> tickers = tickerExtractor.extract(body);
            double sentiment = sentimentParser.parse(body);
            double relevance = relevanceScorer.score(body, context);

            SearchResult sr = SearchResult.builder()
                .sessionId(session.getId())
                .url(r.getUrl())
                .title(r.getTitle())
                .snippet(r.getContent())
                .scrapedContent(body.length() > 8000 ? body.substring(0, 8000) : body)
                .relevanceScore(relevance)
                .tickersFound(tickers.toArray(new String[0]))
                .sentimentScore(sentiment)
                .build();
            resultRepository.save(sr);

            boolean wasUseful = relevance > 0.3 && !tickers.isEmpty();
            credibilityEngine.recordOutcome(r.getUrl(), wasUseful);

            if (Math.abs(sentiment) > 0.15 && !tickers.isEmpty()) {
                UUID causeId = eventPublisher.publish(
                    CognitiveEventType.SCRAPE_COMPLETED,
                    context, "INTELLIGENCE",
                    Map.of("url", r.getUrl(), "sentiment", sentiment),
                    "SearchOrchestrator", null).getId();

                NewsArticle synthetic = NewsArticle.builder()
                    .sourceName(domainOf(r.getUrl()))
                    .title(r.getTitle())
                    .content(body)
                    .url(r.getUrl())
                    .contentHash(UUID.randomUUID().toString())
                    .tickersMentioned(tickers.toArray(new String[0]))
                    .sentimentScore(sentiment)
                    .eventType("SEARCH_DERIVED")
                    .build();
                beliefBridge.processSentimentToBeliefs(synthetic, causeId);
                mutations++;
                useful++;
            }
        }

        long durationMs = System.currentTimeMillis() - startMs;
        session.setUsefulResults(useful);
        session.setBeliefMutationsCaused(mutations);
        session.setDurationMs(durationMs);
        sessionRepository.save(session);

        try {
            broker.convertAndSend(WebSocketTopics.INTELLIGENCE, Map.of(
                "sessionId", session.getId(),
                "trigger", triggerType,
                "context", context,
                "useful", useful,
                "mutations", mutations,
                "durationMs", durationMs
            ));
        } catch (Exception e) {
            log.debug("[WS] intel push failed: {}", e.getMessage());
        }

        log.info("[INTEL] trigger={} ctx={} total={} useful={} mutations={} ms={}",
            triggerType, context, all.size(), useful, mutations, durationMs);
        return session;
    }

    private String domainOf(String url) {
        try { return URI.create(url).getHost(); } catch (Exception e) { return "unknown"; }
    }
}
