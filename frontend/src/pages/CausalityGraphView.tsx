import { useEffect, useState } from 'react';
import ReactFlow, { Background, Controls, Edge, MarkerType, Node } from 'reactflow';
import 'reactflow/dist/style.css';

interface Event {
  id: string;
  createdAt: string;
  eventType: string;
  aggregateId: string;
  aggregateType: string;
  causationId: string | null;
}

export default function CausalityGraphView() {
  const [correlationId, setCorrelationId] = useState('');
  const [nodes, setNodes] = useState<Node[]>([]);
  const [edges, setEdges] = useState<Edge[]>([]);
  const [error, setError] = useState<string | null>(null);

  const load = () => {
    if (!correlationId) return;
    fetch(`/api/cognitive-events/chain/${correlationId}`)
      .then(r => { if (!r.ok) throw new Error(`${r.status}`); return r.json(); })
      .then((events: Event[]) => {
        setError(null);
        const ns: Node[] = events.map((e, i) => ({
          id: e.id,
          position: { x: 250, y: i * 110 },
          data: { label: `${e.eventType}\n${e.aggregateType}:${e.aggregateId}` },
          style: {
            background: e.eventType === 'CONTRADICTION_DETECTED' ? '#7f1d1d' : '#1e3a5f',
            color: '#f1f5f9',
            border: '1px solid #334155',
            fontSize: 11,
            whiteSpace: 'pre-line',
            width: 240,
            padding: 8,
          },
        }));
        const es: Edge[] = events
          .filter(e => e.causationId)
          .map((e, i) => ({
            id: `e${i}`,
            source: e.causationId!,
            target: e.id,
            markerEnd: { type: MarkerType.ArrowClosed, color: '#64748b' },
          }));
        setNodes(ns);
        setEdges(es);
      })
      .catch(err => { setError(err.message); setNodes([]); setEdges([]); });
  };

  return (
    <div className="p-6 space-y-4">
      <h2 className="text-xl font-bold">Causality Graph</h2>
      <div className="flex gap-3">
        <input className="flex-1 bg-card border border-border rounded px-3 py-1.5 text-sm font-mono"
          placeholder="correlation UUID (from event stream)"
          value={correlationId}
          onChange={e => setCorrelationId(e.target.value)} />
        <button className="bg-slate-700 hover:bg-slate-600 px-4 py-1.5 rounded text-sm"
          onClick={load}>load chain</button>
      </div>
      {error && <div className="text-bear text-sm">error: {error}</div>}
      <div className="bg-card border border-border rounded" style={{ height: '70vh' }}>
        <ReactFlow nodes={nodes} edges={edges} fitView>
          <Background color="#1e293b" gap={16} />
          <Controls />
        </ReactFlow>
      </div>
    </div>
  );
}
