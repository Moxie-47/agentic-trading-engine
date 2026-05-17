package com.agentic.trading.ai.controller;

import com.agentic.trading.ai.config.AiProperties;
import com.agentic.trading.ai.dto.ExtractedNewsEvent;
import com.agentic.trading.ai.extraction.NewsEventExtractor;
import com.agentic.trading.constant.ApiPaths;
import com.agentic.trading.exception.NotFoundException;
import com.agentic.trading.news.entity.NewsArticle;
import com.agentic.trading.news.repository.NewsArticleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping(ApiPaths.AI)
@RequiredArgsConstructor
public class AiController {

    private final AiProperties props;
    private final NewsEventExtractor extractor;
    private final NewsArticleRepository articleRepository;

    @PostMapping("/extract")
    public Map<String, Object> extract(@RequestParam("articleId") String articleId) {
        if (!props.isEnabled()) {
            return Map.of("status", "DISABLED", "message", "trading.ai.enabled=false");
        }
        // Hypertable composite PK: lookup by id alone via title search proxy
        // Simpler: fetch recent and match — articleId may be the UUID portion
        List<NewsArticle> recent = articleRepository.findRecent(PageRequest.of(0, 200));
        NewsArticle target = recent.stream()
            .filter(a -> a.getId().toString().equals(articleId))
            .findFirst()
            .orElseThrow(() -> new NotFoundException("article not found: " + articleId));
        Optional<ExtractedNewsEvent> out = extractor.extract(target.getTitle(), target.getContent());
        return Map.of("status", "OK", "extracted", out.orElse(null));
    }

    @GetMapping("/status")
    public Map<String, Object> status() {
        return Map.of(
            "enabled", props.isEnabled(),
            "ollamaUrl", props.getOllamaUrl(),
            "model", props.getModelName(),
            "temperature", props.getTemperature(),
            "timeoutSeconds", props.getTimeoutSeconds()
        );
    }
}
