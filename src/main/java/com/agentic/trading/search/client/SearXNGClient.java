package com.agentic.trading.search.client;

import com.agentic.trading.search.dto.SearXNGResponse;
import com.agentic.trading.search.dto.SearXNGResult;
import com.agentic.trading.util.TokenBucketRateLimiter;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.Duration;
import java.util.Collections;
import java.util.List;

/**
 * HTTP client for the self-hosted SearXNG instance.
 * Queries JSON endpoint, returns ranked results.
 * Globally rate-limited at 5 rps to be polite to the local instance.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SearXNGClient {

    private final WebClient.Builder webClientBuilder;

    @Value("${trading.searxng.base-url:http://localhost:8888}")
    private String baseUrl;

    @Value("${trading.searxng.results-per-query:10}")
    private int resultsPerQuery;

    private final TokenBucketRateLimiter rateLimiter = new TokenBucketRateLimiter(5, Duration.ofSeconds(1));

    public List<SearXNGResult> search(String query, String... categories) {
        rateLimiter.acquire();
        try {
            String categoriesParam = categories.length > 0
                ? String.join(",", categories)
                : "news,general";

            SearXNGResponse response = webClientBuilder.build()
                .get()
                .uri(baseUrl + "/search", uriBuilder -> uriBuilder
                    .queryParam("q", query)
                    .queryParam("format", "json")
                    .queryParam("categories", categoriesParam)
                    .queryParam("language", "en")
                    .queryParam("time_range", "day")
                    .build())
                .retrieve()
                .bodyToMono(SearXNGResponse.class)
                .timeout(Duration.ofSeconds(10))
                .onErrorReturn(new SearXNGResponse())
                .block();

            if (response == null || response.getResults() == null) return Collections.emptyList();
            return response.getResults().stream().limit(resultsPerQuery).toList();
        } catch (Exception e) {
            log.warn("[SEARXNG] search failed q='{}': {}", query, e.getMessage());
            return Collections.emptyList();
        }
    }

    public List<SearXNGResult> searchFinancialNews(String query) {
        return search("India stock market " + query + " NSE BSE", "news");
    }
}
