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

export default function BeliefMutationAudit() {
  const [rows, setRows] = useState<MutationRow[]>([]);
  const [filter, setFilter] = useState('');
  const [source, setSource] = useState('');
  const [beliefType, setBeliefType] = useState('');

  useEffect(() => {
    fetch('/api/beliefs/mutations?limit=200').then(r => r.json()).then(setRows).catch(() => {});
  }, []);

  const visible = rows.filter(r =>
    (!filter || r.beliefKey.toLowerCase().includes(filter.toLowerCase())) &&
    (!source || r.mutationSource.toLowerCase().includes(source.toLowerCase())) &&
    (!beliefType || r.beliefType === beliefType)
  );

  const exportCsv = () => {
    const lines = [
      'createdAt,beliefType,beliefKey,fieldMutated,oldValue,newValue,delta,source,reasoning',
      ...visible.map(r => [
        r.createdAt, r.beliefType, r.beliefKey, r.fieldMutated,
        r.oldValue ?? '', r.newValue ?? '', r.mutationDelta ?? '',
        r.mutationSource, JSON.stringify(r.reasoning ?? ''),
      ].join(',')),
    ].join('\n');
    const blob = new Blob([lines], { type: 'text/csv' });
    const a = document.createElement('a');
    a.href = URL.createObjectURL(blob);
    a.download = 'belief_mutations.csv';
    a.click();
  };

  return (
    <div className="p-6 space-y-4">
      <h2 className="text-xl font-bold">Belief Mutation Audit</h2>
      <div className="flex gap-3 flex-wrap">
        <input placeholder="key contains…" value={filter}
          onChange={e => setFilter(e.target.value)}
          className="bg-card border border-border rounded px-3 py-1.5 text-sm" />
        <input placeholder="source contains…" value={source}
          onChange={e => setSource(e.target.value)}
          className="bg-card border border-border rounded px-3 py-1.5 text-sm" />
        <select value={beliefType} onChange={e => setBeliefType(e.target.value)}
          className="bg-card border border-border rounded px-3 py-1.5 text-sm">
          <option value="">(any type)</option>
          <option value="MARKET">MARKET</option>
          <option value="SECTOR">SECTOR</option>
          <option value="TICKER">TICKER</option>
        </select>
        <button className="bg-slate-700 hover:bg-slate-600 px-4 py-1.5 rounded text-sm" onClick={exportCsv}>
          export csv ({visible.length})
        </button>
      </div>
      <div className="bg-card border border-border rounded overflow-auto max-h-[70vh]">
        <table className="w-full text-xs font-mono">
          <thead className="bg-slate-900 sticky top-0">
            <tr>
              <th className="p-2 text-left">time</th>
              <th className="p-2 text-left">type:key</th>
              <th className="p-2 text-left">field</th>
              <th className="p-2 text-right">old</th>
              <th className="p-2 text-right">new</th>
              <th className="p-2 text-right">Δ</th>
              <th className="p-2 text-left">source</th>
              <th className="p-2 text-left">reasoning</th>
            </tr>
          </thead>
          <tbody>
            {visible.map(r => (
              <tr key={r.id} className="border-t border-slate-800">
                <td className="p-2 text-slate-500">{new Date(r.createdAt).toLocaleTimeString()}</td>
                <td className="p-2">{r.beliefType}:{r.beliefKey}</td>
                <td className="p-2 text-slate-400">{r.fieldMutated}</td>
                <td className="p-2 text-right">{r.oldValue?.toFixed(3) ?? '-'}</td>
                <td className="p-2 text-right">{r.newValue?.toFixed(3) ?? '-'}</td>
                <td className={`p-2 text-right ${(r.mutationDelta ?? 0) > 0 ? 'text-bull' : 'text-bear'}`}>
                  {r.mutationDelta?.toFixed(4) ?? '-'}
                </td>
                <td className="p-2 text-purple-300">{r.mutationSource}</td>
                <td className="p-2 text-slate-400 truncate max-w-md">{r.reasoning}</td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
}
