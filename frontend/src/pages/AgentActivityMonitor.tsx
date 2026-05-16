import { useEffect, useState } from 'react';

interface AgentRow {
  agentId: string;
  displayName: string;
  reliability: number;
  health: string;
  subscribed: string[];
  totalMutations: number | null;
  correctMutations: number | null;
  lastActive: string | null;
}

interface MutationRow {
  agentId: string;
  beliefType: string;
  beliefKey: string;
  fieldMutated: string;
  newConfidence: number | null;
  reasoning: string;
  createdAt: string;
}

const HEALTH_COLOR: Record<string, string> = {
  HEALTHY: 'text-bull',
  DEGRADED: 'text-warn',
  HALTED: 'text-bear',
};

export default function AgentActivityMonitor() {
  const [agents, setAgents] = useState<AgentRow[]>([]);
  const [mutations, setMutations] = useState<Record<string, MutationRow[]>>({});

  useEffect(() => {
    const load = () => {
      fetch('/api/agents').then(r => r.json()).then((rows: AgentRow[]) => {
        setAgents(rows);
        rows.forEach(a => {
          fetch(`/api/agents/${a.agentId}/mutations?limit=5`)
            .then(r => r.json())
            .then((mut: MutationRow[]) => setMutations(prev => ({ ...prev, [a.agentId]: mut })))
            .catch(() => {});
        });
      }).catch(() => {});
    };
    load();
    const id = setInterval(load, 10000);
    return () => clearInterval(id);
  }, []);

  return (
    <div className="p-6 space-y-4">
      <h2 className="text-xl font-bold">Agent Activity</h2>
      <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-4">
        {agents.map(a => (
          <div key={a.agentId} className="bg-card border border-border rounded p-3">
            <div className="flex justify-between items-baseline mb-2">
              <span className="text-sm font-semibold">{a.displayName}</span>
              <span className={`text-xs ${HEALTH_COLOR[a.health] ?? 'text-slate-400'}`}>
                ● {a.health}
              </span>
            </div>
            <div className="text-xs text-slate-400 mb-2">
              reliability {(a.reliability * 100).toFixed(0)}% • subs: {a.subscribed.length}
            </div>
            <div className="text-[11px] text-slate-500 mb-2 break-all">{a.subscribed.join(', ')}</div>
            <div className="text-xs text-slate-300 font-semibold mt-2">last 5 mutations</div>
            <div className="space-y-1 mt-1 text-[11px] font-mono">
              {(mutations[a.agentId] ?? []).length === 0 ? (
                <div className="text-slate-600">none</div>
              ) : (mutations[a.agentId] ?? []).map(m => (
                <div key={m.createdAt + m.beliefKey} className="text-slate-400 truncate">
                  {new Date(m.createdAt).toLocaleTimeString()} • {m.beliefType}:{m.beliefKey} {m.fieldMutated}
                </div>
              ))}
            </div>
          </div>
        ))}
      </div>
    </div>
  );
}
