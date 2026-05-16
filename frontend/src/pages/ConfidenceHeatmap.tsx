import { useEffect, useState } from 'react';

interface HeatmapRow {
  symbol: string;
  sector: string | null;
  bullish: number;
  bearish: number;
  contradiction: number;
}

function colorFor(value: number) {
  const norm = (value - 0.5) * 2; // -1..+1
  if (norm > 0.3)  return `rgba(34,197,94,${Math.min(1, norm)})`;
  if (norm < -0.3) return `rgba(239,68,68,${Math.min(1, Math.abs(norm))})`;
  return 'rgba(148,163,184,0.25)';
}

export default function ConfidenceHeatmap() {
  const [rows, setRows] = useState<HeatmapRow[]>([]);

  useEffect(() => {
    const load = () => fetch('/api/beliefs/heatmap').then(r => r.json()).then(setRows).catch(() => {});
    load();
    const id = setInterval(load, 15000);
    return () => clearInterval(id);
  }, []);

  if (rows.length === 0) {
    return <div className="p-6 text-slate-400">no ticker beliefs yet — heatmap populates as agents and news create them.</div>;
  }

  return (
    <div className="p-6">
      <h2 className="text-xl font-bold mb-4">Confidence Heatmap</h2>
      <div className="overflow-auto bg-card border border-border rounded">
        <table className="w-full text-xs">
          <thead className="bg-slate-900">
            <tr>
              <th className="p-2 text-left">Ticker</th>
              <th className="p-2 text-left">Sector</th>
              <th className="p-2">Bullish</th>
              <th className="p-2">Bearish</th>
              <th className="p-2">Contradiction</th>
            </tr>
          </thead>
          <tbody>
            {rows.map(r => (
              <tr key={r.symbol} className="border-t border-slate-800">
                <td className="p-2 font-mono">{r.symbol}</td>
                <td className="p-2 text-slate-400">{r.sector ?? '-'}</td>
                <td className="p-2 text-center" style={{ background: colorFor(r.bullish) }}>
                  {(r.bullish * 100).toFixed(0)}%
                </td>
                <td className="p-2 text-center" style={{ background: colorFor(1 - r.bearish) }}>
                  {(r.bearish * 100).toFixed(0)}%
                </td>
                <td className="p-2 text-center"
                  style={{ background: r.contradiction > 0.3 ? 'rgba(127,29,29,0.6)' : 'transparent' }}>
                  {r.contradiction.toFixed(2)}
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
