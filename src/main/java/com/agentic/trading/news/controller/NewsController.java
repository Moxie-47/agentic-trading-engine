package com.agentic.trading.news.controller;

import com.agentic.trading.constant.ApiPaths;
import com.agentic.trading.news.entity.NewsArticle;
import com.agentic.trading.news.repository.NewsArticleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(ApiPaths.NEWS)
@RequiredArgsConstructor
public class NewsController {

    private final NewsArticleRepository repository;

    @GetMapping("/recent")
    public List<NewsArticle> recent(@RequestParam(defaultValue = "20") int limit) {
        return repository.findRecent(PageRequest.of(0, Math.max(1, Math.min(200, limit))));
    }

    @GetMapping("/ticker/{symbol}")
    public List<NewsArticle> ticker(@PathVariable String symbol,
                                     @RequestParam(defaultValue = "20") int limit) {
        return repository.findByTickerMentioned(symbol, Math.max(1, Math.min(200, limit)));
    }

    @GetMapping("/search")
    public List<NewsArticle> search(@RequestParam("q") String query,
                                     @RequestParam(defaultValue = "20") int limit) {
        return repository.searchByTitle(query, Math.max(1, Math.min(200, limit)));
    }
}
