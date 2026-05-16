import type { TickerBelief } from '../../types/beliefs';
import ConfidenceBar from './ConfidenceBar';

export default function TickerBeliefCard({ ticker }: { ticker: TickerBelief }) {
  return (
    <div className="bg-card border border-border rounded p-3">
      <div className="flex justify-between items-baseline mb-2">
        <span className="text-sm font-semibold font-mono">{ticker.symbol}</span>
        <span className="text-xs text-slate-500">{ticker.sectorName ?? '-'}</span>
      </div>
      <ConfidenceBar label="bullish" value={ticker.bullishConfidence} type="bull" />
      <ConfidenceBar label="bearish" value={ticker.bearishConfidence} type="bear" />
      {ticker.contradictionScore > 0.2 && (
        <div className="text-xs text-warn">contradiction {(ticker.contradictionScore * 100).toFixed(0)}%</div>
      )}
    </div>
  );
}
