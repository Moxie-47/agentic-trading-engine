import { useState } from 'react';
import { usePolling } from '../hooks/usePolling';
import { useNewsStore } from '../stores/newsStore';
import { fetchRecentNews, searchNews, fetchNewsByTicker } from '../api/news';
import NewsFeed from '../components/news/NewsFeed';

export default function NewsIntelligenceView() {
  const { articles, setArticles } = useNewsStore();
  const [query, setQuery] = useState('');
  const [ticker, setTicker] = useState('');

  usePolling(() => fetchRecentNews(100).then(setArticles).catch(() => {}), 10_000);

  return (
    <div className="p-6 space-y-4">
      <h2 className="text-xl font-bold">News Intelligence</h2>
      <div className="flex gap-3">
        <input className="flex-1 bg-card border border-border rounded px-3 py-1.5 text-sm"
          placeholder="search title (e.g. 'infosys results')" value={query}
          onChange={e => setQuery(e.target.value)} />
        <button className="bg-slate-700 hover:bg-slate-600 px-4 py-1.5 rounded text-sm"
          onClick={() => searchNews(query, 100).then(setArticles).catch(() => {})}>
          search
        </button>
      </div>
      <div className="flex gap-3">
        <input className="bg-card border border-border rounded px-3 py-1.5 text-sm w-32"
          placeholder="TICKER" value={ticker}
          onChange={e => setTicker(e.target.value.toUpperCase())} />
        <button className="bg-slate-700 hover:bg-slate-600 px-4 py-1.5 rounded text-sm"
          onClick={() => fetchNewsByTicker(ticker, 100).then(setArticles).catch(() => {})}>
          by ticker
        </button>
        <button className="bg-slate-700 hover:bg-slate-600 px-4 py-1.5 rounded text-sm"
          onClick={() => fetchRecentNews(100).then(setArticles).catch(() => {})}>
          reset
        </button>
      </div>
      <NewsFeed articles={articles} />
    </div>
  );
}
