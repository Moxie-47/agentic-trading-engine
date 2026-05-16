import type { SectorBelief } from '../../types/beliefs';
import ConfidenceBar from './ConfidenceBar';

export default function SectorBeliefGrid({ sectors }: { sectors: Record<string, SectorBelief> }) {
  const items = Object.values(sectors);
  if (items.length === 0) return <div className="bg-card p-4 rounded text-slate-400">loading sectors…</div>;
  return (
    <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-3">
      {items.map(s => (
        <div key={s.sectorName} className="bg-card border border-border rounded p-3">
          <div className="flex justify-between items-baseline mb-2">
            <span className="text-sm font-semibold">{s.sectorName}</span>
            <span className="text-xs text-slate-500">{s.flowDirection}</span>
          </div>
          <ConfidenceBar label="momentum"    value={s.momentumConfidence}    type="bull" />
          <ConfidenceBar label="sentiment"   value={s.sentimentConfidence}   type="neutral" />
          {s.contradictionScore > 0.3 && (
            <div className="text-xs text-bear">contradiction {(s.contradictionScore * 100).toFixed(0)}%</div>
          )}
        </div>
      ))}
    </div>
  );
}
