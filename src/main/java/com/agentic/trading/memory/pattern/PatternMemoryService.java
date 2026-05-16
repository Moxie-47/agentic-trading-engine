package com.agentic.trading.memory.pattern;

import com.agentic.trading.memory.entity.PatternMemory;
import com.agentic.trading.memory.repository.PatternMemoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class PatternMemoryService {

    private final PatternMemoryRepository repository;

    @Transactional
    public PatternMemory observe(String name, boolean wasCorrect) {
        PatternMemory p = repository.findByPatternName(name).orElseThrow(
            () -> new IllegalArgumentException("Unknown pattern: " + name));
        p.setObservedCount(p.getObservedCount() + 1);
        if (wasCorrect) p.setSuccessCount(p.getSuccessCount() + 1);
        p.setAccuracy(p.getObservedCount() == 0 ? 0.0
            : (double) p.getSuccessCount() / p.getObservedCount());
        p.setLastSeen(Instant.now());
        return repository.save(p);
    }

    public Optional<PatternMemory> find(String name) {
        return repository.findByPatternName(name);
    }
}
