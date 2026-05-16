import { get } from './http';
import type { CognitiveEvent } from '../types/events';

export const fetchRecentEvents = (limit = 100, type?: string) =>
  get<CognitiveEvent[]>(`/cognitive-events?limit=${limit}${type ? `&type=${type}` : ''}`);

export const fetchEventChain = (correlationId: string) =>
  get<CognitiveEvent[]>(`/cognitive-events/chain/${correlationId}`);

export const fetchContradictions = (limit = 50) =>
  get<CognitiveEvent[]>(`/contradictions/recent?limit=${limit}`);
