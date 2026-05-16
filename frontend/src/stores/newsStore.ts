import { create } from 'zustand';
import type { NewsArticle } from '../types/news';

interface NewsStore {
  articles: NewsArticle[];
  setArticles: (a: NewsArticle[]) => void;
  pushArticle: (a: NewsArticle) => void;
}

export const useNewsStore = create<NewsStore>(set => ({
  articles: [],
  setArticles: a => set({ articles: a }),
  pushArticle: a => set(state => ({ articles: [a, ...state.articles].slice(0, 200) })),
}));
