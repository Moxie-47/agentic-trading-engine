package com.agentic.trading.ai.orchestration;

import com.agentic.trading.ai.config.AiProperties;
import com.agentic.trading.ai.dto.ExtractedNewsEvent;
import com.agentic.trading.ai.extraction.LlmExtractionQueue;
import com.agentic.trading.ai.extraction.NewsEventExtractor;
import com.agentic.trading.beliefs.service.BeliefMutationService;
import com.agentic.trading.news.entity.NewsArticle;
import com.agentic.trading.news.parser.TickerExtractor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AiOrchestrationServiceTest {

    private AiProperties props;
    private NewsEventExtractor extractor;
    private BeliefMutationService beliefMutationService;
    private com.agentic.trading.eventsourcing.publisher.CognitiveEventPublisher eventPublisher;
    private LlmExtractionQueue extractionQueue;
    private AiOrchestrationService svc;

    @BeforeEach
    void setUp() {
        props = new AiProperties();
        extractor = Mockito.mock(NewsEventExtractor.class);
        beliefMutationService = Mockito.mock(BeliefMutationService.class);
        eventPublisher = Mockito.mock(com.agentic.trading.eventsourcing.publisher.CognitiveEventPublisher.class);
        extractionQueue = Mockito.mock(LlmExtractionQueue.class);
        svc = new AiOrchestrationService(props, extractor, beliefMutationService, eventPublisher,
            new TickerExtractor(), extractionQueue);
    }

    /**
     * Stub the queue to synchronously execute the work supplier and pass the result to the callback.
     * This lets tests verify belief mutations that happen inside the callback.
     */
    @SuppressWarnings("unchecked")
    private void stubQueueSynchronous() {
        when(extractionQueue.offer(any(Supplier.class), any(Consumer.class))).thenAnswer(inv -> {
            Supplier<Optional<ExtractedNewsEvent>> work = inv.getArgument(0);
            Consumer<Optional<ExtractedNewsEvent>> callback = inv.getArgument(1);
            Optional<ExtractedNewsEvent> result = work.get();
            callback.accept(result);
            return true;
        });
    }

    private NewsArticle article(double relevance) {
        return NewsArticle.builder()
            .id(UUID.randomUUID()).scrapedAt(Instant.now())
            .sourceName("rss").title("Reliance Industries Q4 earnings beat").content("Reliance reported strong quarterly profit growth").url("https://x")
            .relevanceScore(relevance).build();
    }

    @Test
    void extractIfEligible_returnsEmpty_whenAiDisabled() throws Exception {
        props.setEnabled(false);
        var out = svc.extractIfEligible(article(1.0), UUID.randomUUID()).get();
        assertThat(out).isEmpty();
        verify(extractionQueue, never()).offer(any(), any());
    }

    @Test
    void extractIfEligible_returnsEmpty_belowRelevanceThreshold() throws Exception {
        props.setEnabled(true);
        var out = svc.extractIfEligible(article(0.5), UUID.randomUUID()).get();
        assertThat(out).isEmpty();
        verify(extractionQueue, never()).offer(any(), any());
    }

    @Test
    void extractIfEligible_returnsEmpty_whenRelevanceNull() throws Exception {
        props.setEnabled(true);
        NewsArticle a = article(0.9);
        a.setRelevanceScore(null);
        var out = svc.extractIfEligible(a, UUID.randomUUID()).get();
        assertThat(out).isEmpty();
    }

    @Test
    void extractIfEligible_skipsBeliefMutation_whenSentimentNearZero() throws Exception {
        props.setEnabled(true);
        ExtractedNewsEvent ev = ExtractedNewsEvent.builder()
            .eventType("EARNINGS").tickers(List.of("RELIANCE")).sectors(List.of("IT"))
            .sentiment(0.01).confidence(0.8).build();
        when(extractor.extractNow(any(), any())).thenReturn(Optional.of(ev));
        stubQueueSynchronous();
        svc.extractIfEligible(article(0.9), UUID.randomUUID()).get();
        verify(beliefMutationService, never()).mutateTickerBullish(any(), anyDouble(), anyDouble(), any(), any(), any());
    }

    @Test
    void extractIfEligible_appliesTickerAndSectorMutations() throws Exception {
        props.setEnabled(true);
        ExtractedNewsEvent ev = ExtractedNewsEvent.builder()
            .eventType("COMPANY_NEWS").tickers(List.of("RELIANCE", "INFY"))
            .sectors(List.of("IT")).sentiment(0.6).confidence(0.8).build();
        when(extractor.extractNow(any(), any())).thenReturn(Optional.of(ev));
        stubQueueSynchronous();
        UUID cause = UUID.randomUUID();
        svc.extractIfEligible(article(0.9), cause).get();
        verify(beliefMutationService).mutateTickerBullish(eq("RELIANCE"), anyDouble(), anyDouble(), anyString(), anyString(), eq(cause));
        verify(beliefMutationService).mutateTickerBullish(eq("INFY"), anyDouble(), anyDouble(), anyString(), anyString(), eq(cause));
        verify(beliefMutationService).mutateSectorMomentum(eq("IT"), anyDouble(), anyDouble(), anyString(), anyString(), eq(cause));
        // Not MACRO/POLICY → no market mutation
        verify(beliefMutationService, never()).mutateMarketBullish(anyDouble(), anyDouble(), any(), any(), any());
    }

    @Test
    void extractIfEligible_appliesMarketMutation_onMacroEvent() throws Exception {
        props.setEnabled(true);
        ExtractedNewsEvent ev = ExtractedNewsEvent.builder()
            .eventType("MACRO").tickers(null).sectors(null)
            .sentiment(-0.5).confidence(0.7).build();
        when(extractor.extractNow(any(), any())).thenReturn(Optional.of(ev));
        stubQueueSynchronous();
        UUID cause = UUID.randomUUID();
        svc.extractIfEligible(article(0.9), cause).get();
        verify(beliefMutationService).mutateMarketBullish(anyDouble(), anyDouble(), anyString(), anyString(), eq(cause));
    }

    @Test
    void extractIfEligible_skipsBlankTickersAndSectors() throws Exception {
        props.setEnabled(true);
        ExtractedNewsEvent ev = ExtractedNewsEvent.builder()
            .eventType("EARNINGS").tickers(java.util.Arrays.asList("RELIANCE", "", null))
            .sectors(java.util.Arrays.asList("IT", "  ", null)).sentiment(0.5).confidence(0.5).build();
        when(extractor.extractNow(any(), any())).thenReturn(Optional.of(ev));
        stubQueueSynchronous();
        svc.extractIfEligible(article(0.9), UUID.randomUUID()).get();
        verify(beliefMutationService, Mockito.times(1)).mutateTickerBullish(eq("RELIANCE"), anyDouble(), anyDouble(), any(), any(), any());
        verify(beliefMutationService, Mockito.times(1)).mutateSectorMomentum(eq("IT"), anyDouble(), anyDouble(), any(), any(), any());
    }

    @Test
    void extractIfEligible_swallowsMutationExceptions() throws Exception {
        props.setEnabled(true);
        ExtractedNewsEvent ev = ExtractedNewsEvent.builder()
            .eventType("EARNINGS").tickers(List.of("RELIANCE")).sectors(List.of("IT"))
            .sentiment(0.5).confidence(0.5).build();
        when(extractor.extractNow(any(), any())).thenReturn(Optional.of(ev));
        stubQueueSynchronous();
        Mockito.doThrow(new RuntimeException("boom"))
            .when(beliefMutationService).mutateTickerBullish(any(), anyDouble(), anyDouble(), any(), any(), any());
        // Should not throw
        svc.extractIfEligible(article(0.9), UUID.randomUUID()).get();
        // No assertion needed — test passes if no exception thrown
    }
}
