import { useEffect, useState } from 'react';
import {
  fetchOpenPositions, fetchClosedToday, fetchRiskStats,
  fetchKillSwitch, fetchHypotheses, tripKillSwitch, resetKillSwitch,
  type Position, type DailyRiskStats, type KillSwitch, type Hypothesis,
} from '../api/trading';

function pnlColor(v: number | null) {
  if (v == null || v === 0) return 'text-slate-400';
  return v > 0 ? 'text-bull' : 'text-bear';
}

function fmt(v: number | null | undefined, decimals = 2) {
  if (v == null) return '—';
  return v.toFixed(decimals);
}

function pctChange(entry: number, current: number | null) {
  if (!current || entry === 0) return '—';
  return ((current - entry) / entry * 100).toFixed(2) + '%';
}

export default function TradingAnalysisView() {
  const [open, setOpen] = useState<Position[]>([]);
  const [closed, setClosed] = useState<Position[]>([]);
  const [risk, setRisk] = useState<DailyRiskStats | null>(null);
  const [kill, setKill] = useState<KillSwitch | null>(null);
  const [hypos, setHypos] = useState<Hypothesis[]>([]);
  const [err, setErr] = useState('');

  const load = () => {
    Promise.all([
      fetchOpenPositions().then(setOpen),
      fetchClosedToday().then(setClosed),
      fetchRiskStats().then(setRisk),
      fetchKillSwitch().then(setKill),
      fetchHypotheses().then(setHypos),
    ]).catch(e => setErr(e.message));
  };

  useEffect(() => {
    load();
    const id = setInterval(load, 5000);
    return () => clearInterval(id);
  }, []);

  const totalUnrealized = open.reduce((s, p) => s + (p.unrealizedPnl ?? 0), 0);
  const totalRealized = risk?.realizedPnl ?? 0;
  const totalPnl = totalRealized + totalUnrealized;
  const capitalDeployed = open.reduce((s, p) => s + p.capitalDeployed, 0);

  return (
    <div className="p-6 space-y-6 max-w-7xl mx-auto">
      <header>
        <h1 className="text-2xl font-bold">Trading Analysis</h1>
        <p className="text-xs text-slate-400 mt-1">Paper trading • intraday • max 5 positions • auto square-off 15:15 IST</p>
      </header>

      {err && <div className="text-bear text-sm bg-red-900/20 border border-bear rounded p-2">{err}</div>}

      {/* ── Summary Cards ─────────────────────────── */}
      <div className="grid grid-cols-2 md:grid-cols-4 lg:grid-cols-6 gap-3">
        <Card label="Open Positions" value={`${open.length} / 5`} color={open.length >= 5 ? 'text-warn' : 'text-slate-100'} />
        <Card label="Capital Deployed" value={`₹${fmt(capitalDeployed, 0)}`} />
        <Card label="Unrealized P&L" value={`₹${fmt(totalUnrealized)}`} color={pnlColor(totalUnrealized)} />
        <Card label="Realized P&L" value={`₹${fmt(totalRealized)}`} color={pnlColor(totalRealized)} />
        <Card label="Total P&L" value={`₹${fmt(totalPnl)}`} color={pnlColor(totalPnl)} />
        <Card label="Trades Today" value={`${risk?.positionsOpened ?? 0} opened / ${risk?.positionsClosed ?? 0} closed`} />
      </div>

      {/* ── Kill Switch ───────────────────────────── */}
      <div className="flex items-center gap-4 bg-card border border-border rounded p-3">
        <span className="text-sm font-semibold">Kill Switch:</span>
        {kill?.tripped ? (
          <>
            <span className="text-bear font-bold">TRIPPED — {kill.reason}</span>
            <button onClick={() => resetKillSwitch().then(load)} className="text-xs bg-slate-700 hover:bg-slate-600 px-3 py-1 rounded">Reset</button>
          </>
        ) : (
          <>
            <span className="text-bull">Safe</span>
            <button onClick={() => tripKillSwitch('manual').then(load)} className="text-xs bg-red-800 hover:bg-red-700 px-3 py-1 rounded text-white">Trip</button>
          </>
        )}
      </div>

      {/* ── Open Positions ────────────────────────── */}
      <section>
        <h2 className="text-lg font-semibold mb-2">Open Positions</h2>
        {open.length === 0 ? (
          <p className="text-slate-500 text-sm">No open positions. Hypotheses below show pending trade signals.</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead className="text-slate-400 border-b border-border">
                <tr>
                  <th className="text-left p-2">Symbol</th>
                  <th className="text-left p-2">Dir</th>
                  <th className="text-right p-2">Qty</th>
                  <th className="text-right p-2">Entry</th>
                  <th className="text-right p-2">Current</th>
                  <th className="text-right p-2">Change</th>
                  <th className="text-right p-2">P&L</th>
                  <th className="text-right p-2">SL</th>
                  <th className="text-right p-2">Target</th>
                  <th className="text-left p-2">Reason</th>
                </tr>
              </thead>
              <tbody>
                {open.map(p => (
                  <tr key={p.id} className="border-b border-border/50 hover:bg-slate-800/30">
                    <td className="p-2 font-mono font-bold">{p.symbol}</td>
                    <td className="p-2">{p.direction === 'LONG' ? <span className="text-bull">LONG</span> : <span className="text-bear">SHORT</span>}</td>
                    <td className="p-2 text-right">{p.quantity}</td>
                    <td className="p-2 text-right">{fmt(p.entryPrice)}</td>
                    <td className="p-2 text-right">{fmt(p.currentPrice)}</td>
                    <td className={`p-2 text-right ${pnlColor(p.unrealizedPnl)}`}>{pctChange(p.entryPrice, p.currentPrice)}</td>
                    <td className={`p-2 text-right font-semibold ${pnlColor(p.unrealizedPnl)}`}>₹{fmt(p.unrealizedPnl)}</td>
                    <td className="p-2 text-right text-bear">{fmt(p.stopLoss)}</td>
                    <td className="p-2 text-right text-bull">{fmt(p.target)}</td>
                    <td className="p-2 text-xs text-slate-400 max-w-[200px] truncate">{p.entryReason}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {/* ── Active Hypotheses (Pending Signals) ──── */}
      <section>
        <h2 className="text-lg font-semibold mb-2">Active Hypotheses</h2>
        {hypos.length === 0 ? (
          <p className="text-slate-500 text-sm">No active trade hypotheses. The system generates them when conviction is high enough.</p>
        ) : (
          <div className="grid gap-2">
            {hypos.map(h => (
              <div key={h.id} className="bg-card border border-border rounded p-3 flex items-center justify-between">
                <div>
                  <span className="font-mono font-bold mr-2">{h.symbol}</span>
                  <span className={h.direction === 'LONG' ? 'text-bull text-xs' : 'text-bear text-xs'}>{h.direction}</span>
                  <span className="text-xs text-slate-400 ml-3">{h.state}</span>
                </div>
                <div className="flex gap-4 text-xs text-slate-300">
                  <span>confidence: <strong>{(h.confidence * 100).toFixed(0)}%</strong></span>
                  <span>contradiction: {(h.contradictionScore * 100).toFixed(0)}%</span>
                  {h.stopLossHint && <span className="text-bear">SL: {fmt(h.stopLossHint)}</span>}
                  {h.targetHint && <span className="text-bull">T: {fmt(h.targetHint)}</span>}
                </div>
              </div>
            ))}
          </div>
        )}
      </section>

      {/* ── Closed Positions (Today) ──────────────── */}
      <section>
        <h2 className="text-lg font-semibold mb-2">Closed Today</h2>
        {closed.length === 0 ? (
          <p className="text-slate-500 text-sm">No trades closed today yet.</p>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-sm">
              <thead className="text-slate-400 border-b border-border">
                <tr>
                  <th className="text-left p-2">Symbol</th>
                  <th className="text-left p-2">Dir</th>
                  <th className="text-right p-2">Qty</th>
                  <th className="text-right p-2">Entry</th>
                  <th className="text-right p-2">Exit</th>
                  <th className="text-right p-2">P&L</th>
                  <th className="text-left p-2">Exit Reason</th>
                  <th className="text-left p-2">State</th>
                </tr>
              </thead>
              <tbody>
                {closed.map(p => (
                  <tr key={p.id} className="border-b border-border/50 hover:bg-slate-800/30">
                    <td className="p-2 font-mono font-bold">{p.symbol}</td>
                    <td className="p-2">{p.direction}</td>
                    <td className="p-2 text-right">{p.quantity}</td>
                    <td className="p-2 text-right">{fmt(p.entryPrice)}</td>
                    <td className="p-2 text-right">{fmt(p.exitPrice)}</td>
                    <td className={`p-2 text-right font-semibold ${pnlColor(p.realizedPnl)}`}>₹{fmt(p.realizedPnl)}</td>
                    <td className="p-2 text-xs text-slate-400 max-w-[200px] truncate">{p.exitReason}</td>
                    <td className="p-2 text-xs">{p.state === 'STOPPED_OUT' ? <span className="text-bear">STOPPED</span> : <span className="text-bull">CLOSED</span>}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
}

function Card({ label, value, color = 'text-slate-100' }: { label: string; value: string; color?: string }) {
  return (
    <div className="bg-card border border-border rounded p-3">
      <div className="text-[10px] text-slate-500 uppercase tracking-wider">{label}</div>
      <div className={`text-lg font-bold mt-1 ${color}`}>{value}</div>
    </div>
  );
}
