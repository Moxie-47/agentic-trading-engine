import { useEffect, useState } from 'react';

interface Session {
  id: string;
  triggerType: string;
  triggerContext: string | null;
  queryUsed: string;
  resultsCount: number | null;
  usefulResults: number | null;
  beliefMutationsCaused: number | null;
  durationMs: number | null;
  createdAt: string;
}

interface Result {
  id: string;
  url: string;
  title: string;
  snippet: string;
  relevanceScore: number | null;
  sentimentScore: number | null;
  tickersFound: string[];
  createdAt: string;
}

export default function SearchIntelligenceView() {
  const [sessions, setSessions] = useState<Session[]>([]);
  const [active, setActive] = useState<string | null>(null);
  const [results, setResults] = useState<Result[]>([]);
  const [ticker, setTicker] = useState('');

  const loadSessions = () => fetch('/api/intelligence/sessions?limit=30').then(r => r.json()).then(setSessions).catch(() => {});
  useEffect(() => { loadSessions(); const id = setInterval(loadSessions, 15000); return () => clearInterval(id); }, []);

  const open = (id: string) => {
    setActive(id);
    fetch(`/api/intelligence/session/${id}/results`).then(r => r.json()).then(setResults).catch(() => setResults([]));
  };

  const trigger = () => {
    if (!ticker) return;
    fetch(`/api/intelligence/search?ticker=${ticker}`, { method: 'POST' })
      .then(() => setTimeout(loadSessions, 1500));
  };

  return (
    <div className="p-6 space-y-4">
      <h2 className="text-xl font-bold">Search Intelligence</h2>
      <div className="flex gap-3">
        <input placeholder="TICKER" value={ticker}
          onChange={e => setTicker(e.target.value.toUpperCase())}
          className="bg-card border border-border rounded px-3 py-1.5 text-sm w-32" />
        <button className="bg-slate-700 hover:bg-slate-600 px-4 py-1.5 rounded text-sm" onClick={trigger}>
          trigger search
        </button>
      </div>
      <div className="grid grid-cols-1 lg:grid-cols-2 gap-4">
        <div className="bg-card border border-border rounded p-3 max-h-[70vh] overflow-auto">
          <h3 className="text-sm font-semibold mb-2 text-slate-300">recent sessions</h3>
          {sessions.length === 0 ? <p className="text-slate-500 text-sm">no sessions yet.</p> :
            <div className="space-y-1">
              {sessions.map(s => (
                <div key={s.id}
                  className={`p-2 rounded text-xs cursor-pointer ${active === s.id ? 'bg-slate-700' : 'hover:bg-slate-800'}`}
                  onClick={() => open(s.id)}>
                  <div className="flex justify-between">
                    <span className="text-purple-300">{s.triggerType}</span>
                    <span className="text-slate-500">{new Date(s.createdAt).toLocaleTimeString()}</span>
                  </div>
                  <div className="text-slate-400">{s.triggerContext} • {s.usefulResults ?? 0}/{s.resultsCount ?? 0} useful • {s.beliefMutationsCaused ?? 0} mut • {s.durationMs ?? 0}ms</div>
                </div>
              ))}
            </div>
          }
        </div>
        <div className="bg-card border border-border rounded p-3 max-h-[70vh] overflow-auto">
          <h3 className="text-sm font-semibold mb-2 text-slate-300">results</h3>
          {!active ? <p className="text-slate-500 text-sm">select a session.</p> :
            results.length === 0 ? <p className="text-slate-500 text-sm">no results in this session.</p> :
            <div className="space-y-2">
              {results.map(r => (
                <a key={r.id} href={r.url} target="_blank" rel="noopener noreferrer"
                  className="block bg-slate-900 border border-slate-800 rounded p-2 hover:bg-slate-800 transition">
                  <div className="text-sm">{r.title}</div>
                  <div className="text-xs text-slate-400 mt-1">
                    relevance {r.relevanceScore?.toFixed(2) ?? '-'} • sentiment {r.sentimentScore?.toFixed(2) ?? '-'}
                    {r.tickersFound.length > 0 && <span className="ml-2">{r.tickersFound.join(', ')}</span>}
                  </div>
                </a>
              ))}
            </div>
          }
        </div>
      </div>
    </div>
  );
}
