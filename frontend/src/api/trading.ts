import { get, post } from './http';

export interface Position {
  id: string;
  symbol: string;
  direction: string;
  quantity: number;
  entryPrice: number;
  currentPrice: number | null;
  stopLoss: number;
  target: number;
  exitPrice: number | null;
  state: string;
  hypothesisId: string | null;
  unrealizedPnl: number | null;
  realizedPnl: number | null;
  capitalDeployed: number;
  entryConfidence: number | null;
  entryReason: string | null;
  exitReason: string | null;
  isPaperTrade: boolean;
  openedAt: string | null;
  closedAt: string | null;
}

export interface DailyRiskStats {
  tradingDate: string;
  realizedPnl: number;
  unrealizedPnl: number;
  maxDrawdown: number;
  positionsOpened: number;
  positionsClosed: number;
  killSwitchHit: boolean;
}

export interface Hypothesis {
  id: string;
  symbol: string;
  direction: string;
  confidence: number;
  contradictionScore: number;
  state: string;
  expectedMovePct: number | null;
  stopLossHint: number | null;
  targetHint: number | null;
  creationReason: string | null;
  createdAt: string;
}

export interface KillSwitch {
  tripped: boolean;
  reason: string;
}

export const fetchOpenPositions = () => get<Position[]>('/positions/open');
export const fetchClosedToday  = () => get<Position[]>('/positions/closed/today');
export const fetchAllPositions = () => get<Position[]>('/positions');
export const fetchRiskStats    = () => get<DailyRiskStats>('/execution/risk-stats/today');
export const fetchKillSwitch   = () => get<KillSwitch>('/execution/kill-switch');
export const tripKillSwitch    = (reason: string) => post<any>(`/execution/kill-switch?reason=${encodeURIComponent(reason)}`);
export const resetKillSwitch   = () => fetch('/api/execution/kill-switch', { method: 'DELETE' }).then(r => r.json());
export const fetchHypotheses   = () => get<Hypothesis[]>('/hypotheses/active');
