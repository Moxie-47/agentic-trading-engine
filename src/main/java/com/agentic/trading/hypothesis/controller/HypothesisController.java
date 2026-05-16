package com.agentic.trading.hypothesis.controller;

import com.agentic.trading.constant.ApiPaths;
import com.agentic.trading.exception.NotFoundException;
import com.agentic.trading.hypothesis.entity.TradeHypothesis;
import com.agentic.trading.hypothesis.repository.TradeHypothesisRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(ApiPaths.HYPOTHESES)
@RequiredArgsConstructor
public class HypothesisController {

    private final TradeHypothesisRepository repository;

    @GetMapping
    public List<TradeHypothesis> all() {
        return repository.findAll();
    }

    @GetMapping("/active")
    public List<TradeHypothesis> active() {
        return repository.findActiveHypotheses();
    }

    @GetMapping("/{id}")
    public TradeHypothesis byId(@PathVariable String id) {
        return repository.findById(UUID.fromString(id))
            .orElseThrow(() -> new NotFoundException("hypothesis not found: " + id));
    }
}
