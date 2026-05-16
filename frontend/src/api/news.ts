import { get } from './http';
import type { NewsArticle } from '../types/news';

export const fetchRecentNews   = (limit = 20)         => get<NewsArticle[]>(`/news/recent?limit=${limit}`);
export const fetchNewsByTicker = (sym: string, limit = 20) => get<NewsArticle[]>(`/news/ticker/${sym}?limit=${limit}`);
export const searchNews        = (q: string, limit = 20)    => get<NewsArticle[]>(`/news/search?q=${encodeURIComponent(q)}&limit=${limit}`);
