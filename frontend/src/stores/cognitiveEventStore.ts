import { create } from 'zustand';
import type { CognitiveEvent } from '../types/events';

interface CognitiveEventStore {
  events: CognitiveEvent[];
  addEvent: (e: CognitiveEvent) => void;
  setEvents: (e: CognitiveEvent[]) => void;
}

export const useCognitiveEventStore = create<CognitiveEventStore>(set => ({
  events: [],
  addEvent: e => set(state => ({ events: [e, ...state.events].slice(0, 500) })),
  setEvents: e => set({ events: e }),
}));
