import { useEffect, useState } from 'react';
import { useCognitiveEventStore } from '../stores/cognitiveEventStore';
import { fetchRecentEvents } from '../api/cognition';

const TYPES = [
  '', 'BELIEF_MUTATED', 'NEWS_INGESTED', 'CONTRADICTION_DETECTED',
  'SECTOR_SHIFTED', 'REGIME_CHANGED', 'PROPAGATION_TRIGGERED',
];

export default function CognitiveEventStream() {
  const { events, setEvents } = useCognitiveEventStore();
  const [filter, setFilter] = useState('');

  useEffect(() => {
    fetchRecentEvents(200, filter || undefined).then(setEvents).catch(() => {});
  }, [filter, setEvents]);

  return (
    <div className="p-6 space-y-4">
      <h2 className="text-xl font-bold">Cognitive Event Stream</h2>
      <select className="bg-card border border-border rounded px-3 py-1.5 text-sm"
        value={filter} onChange={e => setFilter(e.target.value)}>
        {TYPES.map(t => <option key={t} value={t}>{t || '(all types)'}</option>)}
      </select>
      <div className="bg-card border border-border rounded p-3 max-h-[70vh] overflow-auto text-xs font-mono space-y-1">
        {events.map(e => (
          <div key={e.id} className="flex gap-3 border-b border-slate-800 py-1">
            <span className="text-slate-500 w-20 shrink-0">{new Date(e.createdAt).toLocaleTimeString()}</span>
            <span className="text-purple-400 w-48 shrink-0">{e.eventType}</span>
            <span className="text-sky-400 w-36 shrink-0">{e.aggregateType}:{e.aggregateId}</span>
            <span className="text-slate-400 truncate">{e.payload}</span>
          </div>
        ))}
      </div>
    </div>
  );
}
