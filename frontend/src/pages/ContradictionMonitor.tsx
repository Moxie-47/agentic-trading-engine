import { useEffect, useState } from 'react';
import type { CognitiveEvent } from '../types/events';
import { fetchContradictions } from '../api/cognition';

export default function ContradictionMonitor() {
  const [contradictions, setContradictions] = useState<CognitiveEvent[]>([]);

  useEffect(() => {
    fetchContradictions(100).then(setContradictions).catch(() => {});
    const id = setInterval(() => fetchContradictions(100).then(setContradictions).catch(() => {}), 30000);
    return () => clearInterval(id);
  }, []);

  return (
    <div className="p-6 space-y-4">
      <h2 className="text-xl font-bold">Contradiction Monitor</h2>
      {contradictions.length === 0 ? (
        <p className="text-slate-400 text-sm">no contradictions detected yet.</p>
      ) : (
        <div className="space-y-2">
          {contradictions.map(c => (
            <div key={c.id} className="bg-card border-l-4 border-bear rounded p-3 animate-pulse-once">
              <div className="flex justify-between text-xs text-slate-400">
                <span>{c.aggregateType}:{c.aggregateId}</span>
                <span>{new Date(c.createdAt).toLocaleString()}</span>
              </div>
              <div className="text-sm mt-1 font-mono text-slate-200 break-all">{c.payload}</div>
            </div>
          ))}
        </div>
      )}
    </div>
  );
}
