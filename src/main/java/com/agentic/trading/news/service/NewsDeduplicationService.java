package com.agentic.trading.news.service;

import com.agentic.trading.news.entity.NewsArticle;
import com.agentic.trading.news.repository.NewsArticleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.List;

/**
 * URL- and content-hash-based dedup. Hypertable can't enforce UNIQUE, so we
 * check at the service layer before inserting.
 */
@Service
@RequiredArgsConstructor
public class NewsDeduplicationService {

    private final NewsArticleRepository repository;

    public boolean isDuplicateByUrl(String url) {
        if (url == null) return false;
        List<NewsArticle> existing = repository.findByUrl(url, PageRequest.of(0, 1));
        return !existing.isEmpty();
    }

    public boolean isDuplicateByHash(String hash) {
        if (hash == null) return false;
        List<NewsArticle> existing = repository.findByContentHash(hash, PageRequest.of(0, 1));
        return !existing.isEmpty();
    }

    public String sha256(String content) {
        if (content == null) return "";
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(content.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (Exception e) {
            return Integer.toHexString(content.hashCode());
        }
    }
}
