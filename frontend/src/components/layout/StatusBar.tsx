import { useEffect, useState } from 'react';
import { useBeliefStore } from '../../stores/beliefStore';
import { fetchMarket } from '../../api/beliefs';

interface SystemHealth {
  status: string;
  market: { regime: string; bullishConfidence: number };
  sectors: number;
  tickers: number;
  events1h: number;
  graphEdges: number;
}

export default function StatusBar() {
  const market = useBeliefStore(s => s.market);
  const [health, setHealth] = useState<SystemHealth | null>(null);

  useEffect(() => {
    const load = () => fetch('/api/system/health').then(r => r.json()).then(setHealth).catch(() => {});
    load();
    const id = setInterval(load, 10000);
    return () => clearInterval(id);
  }, []);

  useEffect(() => {
    if (!market) fetchMarket().then(useBeliefStore.getState().setMarket).catch(() => {});
  }, [market]);

  return (
    <div className="h-9 bg-card border-t border-border px-4 flex items-center justify-between text-xs text-slate-400">
      <div className="flex gap-4">
        <span>regime: <span className="text-slate-200">{health?.market?.regime ?? '...'}</span></span>
        <span>bull: <span className="text-bull">{((health?.market?.bullishConfidence ?? 0.5) * 100).toFixed(0)}%</span></span>
        <span>sectors: {health?.sectors ?? '-'}</span>
        <span>tickers: {health?.tickers ?? '-'}</span>
        <span>events/h: {health?.events1h ?? '-'}</span>
        <span>edges: {health?.graphEdges ?? '-'}</span>
      </div>
      <div>{health?.status === 'UP' ? <span className="text-bull">● online</span> : <span className="text-bear">● offline</span>}</div>
    </div>
  );
}
