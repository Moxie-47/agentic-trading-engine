package com.agentic.trading.beliefs.service;

import com.agentic.trading.beliefs.entity.BeliefMutationLog;
import com.agentic.trading.beliefs.repository.BeliefMutationLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BeliefQueryService {

    private final BeliefMutationLogRepository mutationLogRepo;

    public List<BeliefMutationLog> recentMutations(int limit) {
        return mutationLogRepo.findRecent(PageRequest.of(0, Math.max(1, Math.min(500, limit))));
    }

    public List<BeliefMutationLog> mutationsFor(String beliefKey, int limit) {
        return mutationLogRepo.findByBeliefKey(beliefKey, PageRequest.of(0, Math.max(1, Math.min(500, limit))));
    }
}
