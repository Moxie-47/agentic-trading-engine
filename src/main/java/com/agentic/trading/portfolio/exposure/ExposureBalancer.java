package com.agentic.trading.portfolio.exposure;

import com.agentic.trading.execution.entity.Position;
import com.agentic.trading.execution.lifecycle.PositionState;
import com.agentic.trading.execution.repository.PositionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Identifies overweight sectors and recommends reducing the largest
 * position in the worst-offending sector. Recommendation only - actual
 * position reduction is left to a future phase to avoid risk of automated
 * exits during paper validation.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ExposureBalancer {

    private static final double MAX_SECTOR_FRACTION = 0.60;

    private final PositionRepository positionRepository;
    private final SectorConcentrationDetector detector;

    public void warnIfOverweight() {
        List<Position> open = positionRepository.findByStateIn(
            List.of(PositionState.ENTERING, PositionState.ACTIVE));
        if (open.isEmpty()) return;
        Map<String, Double> exposure = detector.exposure(open);
        Map<String, Double> pct = detector.percentExposure(exposure);
        pct.forEach((sector, fraction) -> {
            if (fraction > MAX_SECTOR_FRACTION) {
                log.warn("[PORTFOLIO] sector {} = {}% of deployed capital - consider reducing",
                    sector, String.format("%.0f", fraction * 100));
            }
        });
    }
}
