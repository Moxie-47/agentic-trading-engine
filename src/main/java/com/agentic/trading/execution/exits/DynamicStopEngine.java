package com.agentic.trading.execution.exits;

import com.agentic.trading.execution.entity.Position;
import org.springframework.stereotype.Service;

/**
 * Tightens stop_loss as profit accrues:
 *  - +1% profit: move stop to breakeven
 *  - +1.5% profit: trail 0.5% below current
 */
@Service
public class DynamicStopEngine {

    public Position update(Position position, double currentPrice) {
        if (position.getEntryPrice() == null || position.getEntryPrice() == 0) return position;
        if ("LONG".equalsIgnoreCase(position.getDirection())) {
            double profitPct = ((currentPrice - position.getEntryPrice()) / position.getEntryPrice()) * 100;
            if (profitPct >= 1.5) {
                double trail = currentPrice * 0.995;
                if (trail > position.getStopLoss()) position.setStopLoss(trail);
            } else if (profitPct >= 1.0) {
                if (position.getEntryPrice() > position.getStopLoss()) {
                    position.setStopLoss(position.getEntryPrice());
                }
            }
        } else if ("SHORT".equalsIgnoreCase(position.getDirection())) {
            // For SHORT, profit = price went DOWN. stopLoss is above entry.
            // profitPct is positive when currentPrice < entryPrice.
            double profitPct = ((position.getEntryPrice() - currentPrice) / position.getEntryPrice()) * 100;
            if (profitPct >= 1.5) {
                double trail = currentPrice * 1.005;
                if (trail < position.getStopLoss()) position.setStopLoss(trail);
            } else if (profitPct >= 1.0) {
                if (position.getEntryPrice() < position.getStopLoss()) {
                    position.setStopLoss(position.getEntryPrice());
                }
            }
        }
        return position;
    }
}
