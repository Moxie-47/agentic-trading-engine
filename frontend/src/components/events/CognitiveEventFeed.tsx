import type { CognitiveEvent } from '../../types/events';

const EVENT_COLORS: Record<string, string> = {
  BELIEF_MUTATED: 'text-bull',
  CONTRADICTION_DETECTED: 'text-bear',
  NEWS_INGESTED: 'text-sky-400',
  REGIME_CHANGED: 'text-warn',
  SECTOR_SHIFTED: 'text-purple-400',
};

export default function CognitiveEventFeed({ events }: { events: CognitiveEvent[] }) {
  if (events.length === 0) return <div className="bg-card p-3 text-slate-500 text-sm">no events yet</div>;
  return (
    <div className="bg-card border border-border rounded p-3 max-h-[480px] overflow-auto text-xs font-mono space-y-1">
      {events.slice(0, 100).map(e => (
        <div key={e.id} className="flex gap-2">
          <span className="text-slate-500 shrink-0">{new Date(e.createdAt).toLocaleTimeString()}</span>
          <span className={`shrink-0 w-44 ${EVENT_COLORS[e.eventType] ?? 'text-slate-300'}`}>{e.eventType}</span>
          <span className="text-slate-400 truncate">{e.aggregateType}:{e.aggregateId}</span>
        </div>
      ))}
    </div>
  );
}
