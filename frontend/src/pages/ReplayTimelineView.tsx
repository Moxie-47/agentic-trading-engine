import { useEffect, useState } from 'react';

interface MutationRow {
  id: string;
  createdAt: string;
  beliefType: string;
  beliefKey: string;
  fieldMutated: string;
  oldValue: number | null;
  newValue: number | null;
  mutationDelta: number | null;
  mutationSource: string;
  reasoning: string | null;
}

export default function ReplayTimelineView() {
  const [date, setDate] = useState(new Date().toISOString().split('T')[0]);
  const [ticker, setTicker] = useState('');
  const [mutations, setMutations] = useState<MutationRow[]>([]);
  const [currentIdx, setCurrentIdx] = useState(0);
  const [playing, setPlaying] = useState(false);

  useEffect(() => {
    const url = `/api/beliefs/mutations/history?date=${date}${ticker ? `&ticker=${ticker}` : ''}`;
    fetch(url).then(r => r.json()).then((rows: MutationRow[]) => {
      setMutations(rows);
      setCurrentIdx(0);
    }).catch(() => setMutations([]));
  }, [date, ticker]);

  useEffect(() => {
    if (!playing) return;
    const id = setInterval(() => {
      setCurrentIdx(i => i >= mutations.length - 1 ? (setPlaying(false), i) : i + 1);
    }, 500);
    return () => clearInterval(id);
  }, [playing, mutations.length]);

  const cur = mutations[currentIdx];

  return (
    <div className="p-6 space-y-4">
      <h2 className="text-xl font-bold">Belief Replay</h2>
      <div className="flex gap-3 items-center">
        <input type="date" value={date} onChange={e => setDate(e.target.value)}
          className="bg-card border border-border rounded px-3 py-1.5 text-sm" />
        <input placeholder="TICKER (optional)" value={ticker}
          onChange={e => setTicker(e.target.value.toUpperCase())}
          className="bg-card border border-border rounded px-3 py-1.5 text-sm w-32" />
        <span className="text-xs text-slate-400">{mutations.length} mutations</span>
      </div>
      <div className="space-y-2">
        <input type="range" min={0} max={Math.max(0, mutations.length - 1)} value={currentIdx}
          onChange={e => setCurrentIdx(Number(e.target.value))} className="w-full" />
        <div className="flex items-center gap-3">
          <button className="bg-slate-700 hover:bg-slate-600 px-4 py-1.5 rounded text-sm"
            disabled={mutations.length === 0}
            onClick={() => setPlaying(!playing)}>
            {playing ? 'pause' : 'play'}
          </button>
          <span className="text-xs text-slate-400">
            step {currentIdx + 1} of {mutations.length}
            {cur && ` — ${new Date(cur.createdAt).toLocaleTimeString()}`}
          </span>
        </div>
      </div>
      {cur && (
        <div className="bg-card border border-border rounded p-4 text-sm font-mono">
          <div className="text-slate-400">type: <span className="text-slate-200">{cur.beliefType}:{cur.beliefKey}</span></div>
          <div className="text-slate-400">field: <span className="text-slate-200">{cur.fieldMutated}</span></div>
          <div className="text-slate-400">value:
            {' '}{cur.oldValue?.toFixed(3) ?? '?'} →
            <span className={(cur.newValue ?? 0) > (cur.oldValue ?? 0) ? 'text-bull' : 'text-bear'}>
              {' '}{cur.newValue?.toFixed(3) ?? '?'}
            </span>
            {' (Δ '}{cur.mutationDelta?.toFixed(4) ?? '?'}{')'}
          </div>
          <div className="text-slate-400">source: <span className="text-purple-300">{cur.mutationSource}</span></div>
          {cur.reasoning && <div className="text-slate-500 mt-2 whitespace-pre-wrap">{cur.reasoning}</div>}
        </div>
      )}
    </div>
  );
}
