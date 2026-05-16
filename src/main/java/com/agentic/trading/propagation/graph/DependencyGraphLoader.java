package com.agentic.trading.propagation.graph;

import com.agentic.trading.propagation.entity.BeliefDependency;
import com.agentic.trading.propagation.repository.BeliefDependencyRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class DependencyGraphLoader {

    private final BeliefDependencyRepository repository;
    private final BeliefDependencyGraph graph;

    @Transactional
    public BeliefDependency add(String sourceType, String sourceKey,
                                 String targetType, String targetKey,
                                 String dependencyType, double weight) {
        BeliefDependency row = BeliefDependency.builder()
            .sourceType(sourceType).sourceKey(sourceKey)
            .targetType(targetType).targetKey(targetKey)
            .dependencyType(dependencyType).propagationWeight(weight)
            .isActive(true).build();
        BeliefDependency saved = repository.save(row);
        graph.reload();
        return saved;
    }
}
