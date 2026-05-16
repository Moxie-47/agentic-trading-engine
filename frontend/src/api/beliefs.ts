import { get } from './http';
import type { MarketBelief, SectorBelief, TickerBelief, BeliefMutationLog } from '../types/beliefs';

export const fetchMarket   = ()                 => get<MarketBelief>('/beliefs/market');
export const fetchSectors  = ()                 => get<SectorBelief[]>('/beliefs/sectors');
export const fetchTickers  = ()                 => get<TickerBelief[]>('/beliefs/tickers');
export const fetchTicker   = (symbol: string)   => get<TickerBelief>(`/beliefs/ticker/${symbol}`);
export const fetchMutations = (limit = 50)      => get<BeliefMutationLog[]>(`/beliefs/mutations?limit=${limit}`);
