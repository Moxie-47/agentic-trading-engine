package com.agentic.trading.search.service;

import com.agentic.trading.search.client.SearXNGClient;
import com.agentic.trading.search.dto.SearXNGResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SearchService {

    private final SearXNGClient client;

    public List<SearXNGResult> news(String query) {
        return client.search(query, "news");
    }

    public List<SearXNGResult> financial(String query) {
        return client.searchFinancialNews(query);
    }
}
