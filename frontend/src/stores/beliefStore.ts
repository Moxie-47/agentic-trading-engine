import { create } from 'zustand';
import type { MarketBelief, SectorBelief, TickerBelief } from '../types/beliefs';

interface BeliefStore {
  market: MarketBelief | null;
  sectors: Record<string, SectorBelief>;
  tickers: Record<string, TickerBelief>;
  setMarket: (m: MarketBelief) => void;
  setSectors: (s: SectorBelief[]) => void;
  setTickers: (t: TickerBelief[]) => void;
  applyMutation: (msg: BeliefMutationMessage) => void;
}

interface BeliefMutationMessage {
  beliefType: string;
  beliefKey: string;
  field: string;
  old: number;
  new: number;
  delta: number;
  source: string;
  reasoning: string;
}

export const useBeliefStore = create<BeliefStore>(set => ({
  market: null,
  sectors: {},
  tickers: {},
  setMarket: m => set({ market: m }),
  setSectors: s => set({ sectors: Object.fromEntries(s.map(x => [x.sectorName, x])) }),
  setTickers: t => set({ tickers: Object.fromEntries(t.map(x => [x.symbol, x])) }),
  applyMutation: msg => set(state => {
    if (msg.beliefType === 'MARKET' && state.market) {
      return { market: { ...state.market, [keyOf(msg.field)]: msg.new } as MarketBelief };
    }
    if (msg.beliefType === 'SECTOR') {
      const existing = state.sectors[msg.beliefKey];
      if (!existing) return state;
      return {
        sectors: {
          ...state.sectors,
          [msg.beliefKey]: { ...existing, [keyOf(msg.field)]: msg.new } as SectorBelief,
        },
      };
    }
    if (msg.beliefType === 'TICKER') {
      const existing = state.tickers[msg.beliefKey] ?? ({
        id: 0, symbol: msg.beliefKey, sectorName: null,
        bullishConfidence: 0.5, bearishConfidence: 0.5, volumeConfidence: 0.5,
        newsSentiment: 0.5, contradictionScore: 0, lastMutationReason: null,
        updatedAt: new Date().toISOString(),
      } as TickerBelief);
      return {
        tickers: {
          ...state.tickers,
          [msg.beliefKey]: { ...existing, [keyOf(msg.field)]: msg.new } as TickerBelief,
        },
      };
    }
    return state;
  }),
}));

function keyOf(field: string): string {
  return field.replace(/_([a-z])/g, (_, c) => c.toUpperCase());
}
