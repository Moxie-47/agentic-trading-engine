import type { MarketBelief } from '../../types/beliefs';
import ConfidenceBar from './ConfidenceBar';

export default function MarketBeliefCard({ market }: { market: MarketBelief | null }) {
  if (!market) return <div className="bg-card p-4 rounded text-slate-400">loading market belief…</div>;
  return (
    <div className="bg-card border border-border rounded p-4">
      <div className="flex justify-between items-baseline mb-3">
        <h3 className="text-sm font-semibold text-slate-200">Market</h3>
        <span className="text-xs text-slate-500">regime: <span className="text-slate-200">{market.activeRegime}</span></span>
      </div>
      <ConfidenceBar label="bullish"    value={market.bullishConfidence}    type="bull" />
      <ConfidenceBar label="bearish"    value={market.bearishConfidence}    type="bear" />
      <ConfidenceBar label="volatility" value={market.volatilityConfidence} type="neutral" />
      {market.lastMutationReason && (
        <div className="mt-2 text-xs text-slate-500 truncate">last: {market.lastMutationReason}</div>
      )}
    </div>
  );
}
