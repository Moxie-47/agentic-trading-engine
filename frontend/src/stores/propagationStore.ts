import { create } from 'zustand';

interface PropagationEntry {
  ts: string;
  trigger: string;
  affected: number;
  depth: number;
  durationMs: number;
}

interface PropagationStore {
  recent: PropagationEntry[];
  push: (e: PropagationEntry) => void;
}

export const usePropagationStore = create<PropagationStore>(set => ({
  recent: [],
  push: e => set(state => ({ recent: [e, ...state.recent].slice(0, 100) })),
}));
