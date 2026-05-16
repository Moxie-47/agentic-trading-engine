package com.agentic.trading.propagation.dampening;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class DampeningService {

    @Value("${trading.belief.dampening-factor:0.75}")
    private double dampeningFactor;

    public double applyHop(double delta, int hopDepth) {
        return delta * Math.pow(dampeningFactor, hopDepth);
    }

    public double dampeningFactor() { return dampeningFactor; }
}
