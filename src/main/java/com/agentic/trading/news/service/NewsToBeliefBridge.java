package com.agentic.trading.news.service;

import com.agentic.trading.beliefs.service.BeliefMutationService;
import com.agentic.trading.news.entity.NewsArticle;
import com.agentic.trading.news.entity.NewsSource;
import com.agentic.trading.news.repository.NewsSourceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.UUID;

/**
 * Translates processed article sentiment into belief mutations on the
 * mentioned tickers and sectors. Macro/policy items also nudge the market
 * belief.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class NewsToBeliefBridge {

    private final BeliefMutationService beliefMutationService;
    private final NewsSourceRepository sourceRepository;

    public void processSentimentToBeliefs(NewsArticle article, UUID causationEventId) {
        if (article.getSentimentScore() == null || article.getSentimentScore() == 0.0) return;
        double sentiment = article.getSentimentScore();
        double reliability = sourceRepository.findBySourceName(article.getSourceName())
            .map(NewsSource::getReliabilityScore)
            .orElse(0.5);

        String reasoning = String.format("News: %s [%s] sentiment=%.2f",
            article.getTitle(), article.getSourceName(), sentiment);

        if (article.getSectorsMentioned() != null) {
            for (String sector : article.getSectorsMentioned()) {
                beliefMutationService.mutateSectorMomentum(
                    sector, sentiment * 0.15, reliability,
                    "NewsToBeliefBridge", reasoning, causationEventId);
            }
        }

        if (article.getTickersMentioned() != null) {
            for (String ticker : article.getTickersMentioned()) {
                if (sentiment > 0) {
                    beliefMutationService.mutateTickerBullish(
                        ticker, sentiment * 0.25, reliability,
                        "NewsToBeliefBridge", reasoning, causationEventId);
                } else {
                    beliefMutationService.mutateTickerBearish(
                        ticker, Math.abs(sentiment) * 0.25, reliability,
                        "NewsToBeliefBridge", reasoning, causationEventId);
                }
            }
        }

        if ("MACRO".equals(article.getEventType()) || "POLICY".equals(article.getEventType())) {
            beliefMutationService.mutateMarketBullish(
                sentiment * 0.10, reliability,
                "NewsToBeliefBridge", reasoning, causationEventId);
        }
    }
}
