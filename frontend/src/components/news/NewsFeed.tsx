import type { NewsArticle } from '../../types/news';

export default function NewsFeed({ articles }: { articles: NewsArticle[] }) {
  if (articles.length === 0) return <div className="bg-card p-3 text-slate-500 text-sm">no articles yet</div>;
  return (
    <div className="space-y-2 max-h-[480px] overflow-auto">
      {articles.map(a => (
        <a key={a.id} href={a.url} target="_blank" rel="noopener noreferrer"
           className="block bg-card border border-border rounded p-3 hover:bg-slate-800/50 transition">
          <div className="flex justify-between items-baseline gap-2">
            <span className="text-sm font-semibold truncate flex-1">{a.title}</span>
            <span className={a.sentimentScore && a.sentimentScore > 0 ? 'text-bull text-xs'
              : a.sentimentScore && a.sentimentScore < 0 ? 'text-bear text-xs' : 'text-slate-500 text-xs'}>
              {a.sentimentScore != null ? a.sentimentScore.toFixed(2) : '-'}
            </span>
          </div>
          <div className="text-xs text-slate-400 mt-1">
            {a.sourceName} • {a.eventType ?? '-'}
            {a.tickersMentioned && a.tickersMentioned.length > 0 && (
              <span className="ml-2">{a.tickersMentioned.slice(0, 5).join(', ')}</span>
            )}
          </div>
        </a>
      ))}
    </div>
  );
}
