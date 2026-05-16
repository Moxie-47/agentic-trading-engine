interface Props {
  label: string;
  value: number;
  type: 'bull' | 'bear' | 'neutral';
}

export default function ConfidenceBar({ label, value, type }: Props) {
  const pct = Math.max(0, Math.min(100, Math.round(value * 100)));
  const color = type === 'bull' ? '#22c55e' : type === 'bear' ? '#ef4444' : '#94a3b8';
  return (
    <div className="mb-2">
      <div className="flex justify-between text-xs mb-1">
        <span className="text-slate-400">{label}</span>
        <span style={{ color }}>{pct}%</span>
      </div>
      <div className="h-1.5 bg-slate-800 rounded">
        <div className="h-full rounded transition-all duration-500"
          style={{ width: `${pct}%`, backgroundColor: color }} />
      </div>
    </div>
  );
}
