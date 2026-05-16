package com.agentic.trading.memory.regime;

import com.agentic.trading.memory.entity.RegimeMemory;
import com.agentic.trading.memory.repository.RegimeMemoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class RegimeMemoryService {

    private final RegimeMemoryRepository repository;

    public RegimeMemory record(RegimeMemory entry) {
        return repository.save(entry);
    }

    public List<RegimeMemory> byType(String regimeType) {
        return repository.findByRegimeType(regimeType);
    }
}
