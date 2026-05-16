import { useEffect, useState } from 'react';
import ReactFlow, { Background, Controls, Edge, Node, MarkerType } from 'reactflow';
import 'reactflow/dist/style.css';

interface DependencyEdge {
  sourceType: string;
  sourceKey: string;
  targetType: string;
  targetKey: string;
  dependencyType: string;
  propagationWeight: number;
}

export default function PropagationGraphView() {
  const [nodes, setNodes] = useState<Node[]>([]);
  const [edges, setEdges] = useState<Edge[]>([]);

  useEffect(() => {
    fetch('/api/propagation/graph')
      .then(r => r.json())
      .then((data: { edges: DependencyEdge[] }) => {
        const nodeMap = new Map<string, Node>();
        const layer: Record<string, number> = { MARKET: 0, SECTOR: 1, TICKER: 2 };
        const xCounter: Record<string, number> = { MARKET: 0, SECTOR: 0, TICKER: 0 };
        const ensureNode = (type: string, key: string) => {
          const id = `${type}:${key}`;
          if (!nodeMap.has(id)) {
            const x = (xCounter[type] ?? 0) * 160;
            const y = (layer[type] ?? 0) * 160;
            xCounter[type] = (xCounter[type] ?? 0) + 1;
            nodeMap.set(id, {
              id,
              position: { x, y },
              data: { label: `${type}:${key}` },
              style: {
                background: type === 'MARKET' ? '#1e293b' : type === 'SECTOR' ? '#0f3a5f' : '#064e3b',
                color: '#f1f5f9',
                border: '1px solid #334155',
                fontSize: 11,
              },
            });
          }
        };
        const rfEdges: Edge[] = data.edges.map((e, i) => {
          ensureNode(e.sourceType, e.sourceKey);
          ensureNode(e.targetType, e.targetKey);
          return {
            id: `e${i}`,
            source: `${e.sourceType}:${e.sourceKey}`,
            target: `${e.targetType}:${e.targetKey}`,
            label: e.propagationWeight.toFixed(2),
            style: { strokeWidth: 1 + e.propagationWeight * 2, stroke: '#475569' },
            labelStyle: { fontSize: 9, fill: '#94a3b8' },
            markerEnd: { type: MarkerType.ArrowClosed, color: '#64748b' },
          };
        });
        setNodes(Array.from(nodeMap.values()));
        setEdges(rfEdges);
      })
      .catch(() => {});
  }, []);

  return (
    <div className="p-6">
      <h2 className="text-xl font-bold mb-4">Propagation Graph</h2>
      <div className="bg-card border border-border rounded" style={{ height: '70vh' }}>
        <ReactFlow nodes={nodes} edges={edges} fitView>
          <Background color="#1e293b" gap={16} />
          <Controls />
        </ReactFlow>
      </div>
    </div>
  );
}
