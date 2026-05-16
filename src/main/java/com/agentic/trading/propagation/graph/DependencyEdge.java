package com.agentic.trading.propagation.graph;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DependencyEdge {
    private String sourceType;
    private String sourceKey;
    private String targetType;
    private String targetKey;
    private String dependencyType;
    private double propagationWeight;
}
